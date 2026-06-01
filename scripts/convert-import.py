#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Converts exam CSV (UTF-8, semicolon) to import/ folder for ChitaiGorod.
Used by convert-import.sh (Linux) and optionally from Windows (python convert-import.py).
"""

import csv
import json
import re
import sys
from pathlib import Path
from typing import Optional


def project_root() -> Path:
    return Path(__file__).resolve().parent.parent


def load_mapping(mapping_path: Path) -> dict:
    with mapping_path.open(encoding="utf-8") as file:
        return json.load(file)


def normalize_header(text: str) -> str:
    if not text:
        return ""
    text = text.strip()
    if text.startswith("\ufeff"):
        text = text[1:]
    return text.lower()


def find_column(headers: list, aliases: list) -> Optional[str]:
    normalized = {normalize_header(h): h for h in headers}
    for alias in aliases:
        key = alias.lower()
        if key in normalized:
            return normalized[key]
        for header_key, original in normalized.items():
            if key in header_key:
                return original
    return None


def escape_field(value: str) -> str:
    if value is None:
        value = ""
    value = str(value)
    if ";" in value or '"' in value or "\n" in value or "\r" in value:
        return '"' + value.replace('"', '""') + '"'
    return value


def normalize_number(text: str) -> str:
    if not text or not str(text).strip():
        return "0"
    cleaned = str(text).strip().replace(",", ".").replace(" ", "")
    cleaned = re.sub(r"[^0-9.]", "", cleaned)
    return cleaned if cleaned else "0"


def normalize_role(text: str, role_aliases: dict) -> str:
    if not text or not str(text).strip():
        return "CLIENT"
    key = str(text).strip().lower()
    if key in role_aliases:
        return role_aliases[key]
    upper = str(text).strip().upper()
    if upper in ("ADMIN", "MANAGER", "CLIENT", "GUEST"):
        return upper
    return "CLIENT"


def normalize_photo(text: str) -> str:
    if not text or not str(text).strip():
        return ""
    value = str(text).strip()
    if value.startswith("/"):
        return value
    if re.search(r"\.(jpg|jpeg|png|gif|webp)$", value, re.I):
        return "/images/products/" + value
    return value


def detect_file_kind(filename: str, headers: list, mapping: dict) -> str:
    lower = filename.lower()
    for pattern in mapping["filePatterns"].get("products", []):
        if pattern.lower() in lower:
            return "products"
    for pattern in mapping["filePatterns"].get("users", []):
        if pattern.lower() in lower:
            return "users"
    if find_column(headers, mapping["columns"]["users"].get("login", [])):
        return "users"
    if find_column(headers, mapping["columns"]["products"].get("name", [])):
        return "products"
    return "unknown"


def read_csv_rows(path: Path) -> tuple[list[str], list[dict]]:
    with path.open(encoding="utf-8-sig", newline="") as file:
        reader = csv.DictReader(file, delimiter=";")
        headers = reader.fieldnames or []
        rows = list(reader)
    return headers, rows


def write_csv_file(path: Path, header: str, lines: list[str]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    content = [header] + lines
    path.write_text("\n".join(content) + "\n", encoding="utf-8-sig")


def main() -> int:
    root = project_root()
    source_dir = root / "source-import"
    target_dir = root / "import"
    mapping_path = root / "scripts" / "import-mapping.json"

    args = sys.argv[1:]
    index = 0
    while index < len(args):
        if args[index] == "-SourceDir" and index + 1 < len(args):
            source_dir = Path(args[index + 1])
            if not source_dir.is_absolute():
                source_dir = root / source_dir
            index += 2
        elif args[index] == "-TargetDir" and index + 1 < len(args):
            target_dir = Path(args[index + 1])
            if not target_dir.is_absolute():
                target_dir = root / target_dir
            index += 2
        else:
            index += 1

    if not source_dir.is_dir():
        print("ERROR: source folder not found:", source_dir)
        print("Usage: ./convert.sh -SourceDir path/to/csv")
        return 1

    if not mapping_path.is_file():
        print("ERROR: mapping not found:", mapping_path)
        return 1

    mapping = load_mapping(mapping_path)
    role_aliases = {k.lower(): v for k, v in mapping.get("roleAliases", {}).items()}

    product_bundles = []
    user_bundles = []

    print("Source:", source_dir)
    print("Target:", target_dir)
    print()

    for csv_path in sorted(source_dir.glob("*.csv")):
        headers, rows = read_csv_rows(csv_path)
        if not rows:
            print("Skip (empty):", csv_path.name)
            continue
        kind = detect_file_kind(csv_path.name, headers, mapping)
        print(f"{csv_path.name} -> {kind}")
        if kind == "products":
            product_bundles.append((headers, rows))
        elif kind == "users":
            user_bundles.append((headers, rows))
        else:
            print("  Unknown type. Edit scripts/import-mapping.json")

    categories = set()
    manufacturers = set()
    suppliers = set()
    product_lines = []

    product_columns = mapping["columns"]["products"]
    for headers, rows in product_bundles:
        col_map = {}
        for field, aliases in product_columns.items():
            col_map[field] = find_column(headers, aliases)

        for row in rows:
            name_col = col_map.get("name")
            name = row.get(name_col, "").strip() if name_col else ""
            if not name:
                continue

            description = row.get(col_map.get("description") or "", "") or ""
            price = normalize_number(row.get(col_map.get("price") or "", "") or "")
            unit = (row.get(col_map.get("unit") or "", "") or "шт").strip().rstrip(".")
            qty_raw = row.get(col_map.get("quantityInStock") or "", "") or "0"
            qty_digits = re.sub(r"[^0-9]", "", str(qty_raw))
            qty = qty_digits if qty_digits else "0"
            discount = normalize_number(row.get(col_map.get("discountPercentage") or "", "") or "0")
            category = (row.get(col_map.get("categoryName") or "", "") or "").strip()
            manufacturer = (row.get(col_map.get("manufacturerName") or "", "") or "").strip()
            supplier = (row.get(col_map.get("supplierName") or "", "") or "").strip()
            photo = normalize_photo(row.get(col_map.get("photoPath") or "", "") or "")

            if category:
                categories.add(category)
            if manufacturer:
                manufacturers.add(manufacturer)
            if supplier:
                suppliers.add(supplier)

            line = ";".join([
                escape_field(photo),
                escape_field(name),
                escape_field(description.strip()),
                price,
                escape_field(unit),
                qty,
                discount,
                escape_field(category),
                escape_field(manufacturer),
                escape_field(supplier),
            ])
            product_lines.append(line)

    user_lines = []
    user_columns = mapping["columns"]["users"]
    for headers, rows in user_bundles:
        col_map = {}
        for field, aliases in user_columns.items():
            col_map[field] = find_column(headers, aliases)

        for row in rows:
            login_col = col_map.get("login")
            login = row.get(login_col, "").strip() if login_col else ""
            if not login:
                continue
            password = (row.get(col_map.get("password") or "", "") or "123456").strip()
            full_name_col = col_map.get("fullName")
            full_name = row.get(full_name_col, "").strip() if full_name_col else login
            role_col = col_map.get("roleName")
            role_raw = row.get(role_col, "") if role_col else ""
            role = normalize_role(role_raw, role_aliases)

            line = ";".join([
                escape_field(login),
                escape_field(password),
                escape_field(full_name),
                role,
            ])
            user_lines.append(line)

    write_csv_file(target_dir / "roles.csv", "roleName", ["GUEST", "CLIENT", "MANAGER", "ADMIN"])
    write_csv_file(target_dir / "categories.csv", "name", [escape_field(c) for c in sorted(categories)])
    write_csv_file(target_dir / "manufacturers.csv", "name", [escape_field(m) for m in sorted(manufacturers)])
    write_csv_file(target_dir / "suppliers.csv", "name", [escape_field(s) for s in sorted(suppliers)])
    write_csv_file(
        target_dir / "products.csv",
        "photoPath;name;description;price;unit;quantityInStock;discountPercentage;categoryName;manufacturerName;supplierName",
        product_lines,
    )
    write_csv_file(
        target_dir / "users.csv",
        "login;password;fullName;roleName",
        user_lines,
    )

    print()
    print("Done:", target_dir)
    print("  products:", len(product_lines))
    print("  users:   ", len(user_lines))
    print()
    print("Next: rm -rf data && ./mvnw spring-boot:run")
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Convertit la table ANSES Ciqual (XML ou CSV) vers assets/ciqual_foods.json.

Source officielle ANSES Ciqual : https://ciqual.anses.fr/ (ou https://doi.org/10.57745/RDMHWY)

Usage:
    python3 scripts/import_ciqual.py --csv chemin/vers/Table_Ciqual.csv --out app/src/main/assets/ciqual_foods.json
"""

import argparse
import csv
import json
from pathlib import Path


def parse_float(raw: str | None) -> float:
    if not raw:
        return 0.0
    cleaned = raw.strip().replace(",", ".").replace("<", "").replace("traces", "0").replace("-", "")
    try:
        return round(float(cleaned), 2)
    except ValueError:
        return 0.0


def find_col(headers: list[str], *keywords: str) -> str | None:
    for header in headers:
        lower = header.lower()
        if all(k.lower() in lower for k in keywords):
            return header
    return None


def main() -> None:
    parser = argparse.ArgumentParser(description="Convertir ANSES Ciqual CSV en JSON embarqué.")
    parser.add_argument("--csv", required=True, help="Fichier CSV exporté depuis Table Ciqual")
    parser.add_argument("--out", default="app/src/main/assets/ciqual_foods.json", help="Chemin JSON de sortie")
    parser.add_argument("--delimiter", default=";", help="Séparateur CSV (par défaut ';')")
    args = parser.parse_args()

    src = Path(args.csv)
    rows: list[dict] = []

    with src.open("r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f, delimiter=args.delimiter)
        headers = reader.fieldnames or []

        col_name = find_col(headers, "alim_nom_fr") or find_col(headers, "nom")
        col_kcal = find_col(headers, "energie", "kcal") or find_col(headers, "kcal")
        col_prot = find_col(headers, "prot")
        col_carb = find_col(headers, "glucid")
        col_sugar = find_col(headers, "sucr")
        col_fat = find_col(headers, "lipid")
        col_sat = find_col(headers, "satur")
        col_fiber = find_col(headers, "fibr")
        col_salt = find_col(headers, "sel")

        if not col_name or not col_kcal:
            raise SystemExit(f"Colonnes obligatoires introuvables dans {headers}")

        for item in reader:
            name = (item.get(col_name) or "").strip()
            if not name:
                continue
            kcal = parse_float(item.get(col_kcal))
            rows.append(
                {
                    "name": name,
                    "caloriesPer100g": kcal,
                    "proteinPer100g": parse_float(item.get(col_prot)),
                    "carbsPer100g": parse_float(item.get(col_carb)),
                    "sugarsPer100g": parse_float(item.get(col_sugar)),
                    "fatPer100g": parse_float(item.get(col_fat)),
                    "saturatedFatPer100g": parse_float(item.get(col_sat)),
                    "fiberPer100g": parse_float(item.get(col_fiber)),
                    "saltPer100g": parse_float(item.get(col_salt)),
                    "nutriScore": "UNKNOWN",
                    "novaGroup": "GROUP_1",
                }
            )

    out_path = Path(args.out)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(rows, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Exporté {len(rows)} aliments Ciqual vers {out_path}")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Builds all 27 category JSON files + lightweight search index.json in app/src/main/assets/data/exercises/."""
import json
import os
import sys

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, SCRIPT_DIR)

from cat_upper_push_pull import build_chest, build_back, build_shoulders
from cat_arms_core import build_biceps, build_triceps, build_forearms, build_abs_core
from cat_lower_full import build_glutes, build_quads, build_hamstrings, build_calves, build_full_body
from cat_cardio_hiit_plyo import build_cardio, build_hiit, build_plyometrics, build_calisthenics
from cat_mind_body import build_mobility, build_stretching, build_yoga, build_pilates
from cat_tools_special import (
    build_kettlebell, build_resistance_band, build_rehab_prehab,
    build_warmups, build_cooldowns, build_sports_conditioning, build_kids_and_seniors
)

OUT_DIR = os.path.normpath(os.path.join(SCRIPT_DIR, "..", "app", "src", "main", "assets", "data", "exercises"))

CATEGORIES = [
    ("chest", "Chest", build_chest),
    ("back", "Back", build_back),
    ("shoulders", "Shoulders", build_shoulders),
    ("biceps", "Biceps", build_biceps),
    ("triceps", "Triceps", build_triceps),
    ("forearms", "Forearms", build_forearms),
    ("abs-core", "Abs & Core", build_abs_core),
    ("glutes", "Glutes", build_glutes),
    ("quads", "Quads", build_quads),
    ("hamstrings", "Hamstrings", build_hamstrings),
    ("calves", "Calves", build_calves),
    ("full-body", "Full Body", build_full_body),
    ("cardio", "Cardio", build_cardio),
    ("hiit", "HIIT", build_hiit),
    ("plyometrics", "Plyometrics", build_plyometrics),
    ("mobility", "Mobility", build_mobility),
    ("stretching", "Stretching", build_stretching),
    ("yoga", "Yoga", build_yoga),
    ("pilates", "Pilates", build_pilates),
    ("calisthenics", "Calisthenics", build_calisthenics),
    ("kettlebell", "Kettlebell", build_kettlebell),
    ("resistance-band", "Resistance Band", build_resistance_band),
    ("rehab-prehab", "Rehab & Prehab", build_rehab_prehab),
    ("warmups", "Warmups", build_warmups),
    ("cooldowns", "Cooldowns", build_cooldowns),
    ("sports-conditioning", "Sports Conditioning", build_sports_conditioning),
    ("kids-and-seniors", "Kids, Seniors & Prenatal", build_kids_and_seniors),
]

def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    category_meta = []
    search_index = []
    running_total = 0

    for slug, title, builder in CATEGORIES:
        exercises = builder()
        file_name = f"{slug}.json"
        file_path = os.path.join(OUT_DIR, file_name)
        payload = {
            "category": slug,
            "title": title,
            "count": len(exercises),
            "exercises": exercises,
        }
        with open(file_path, "w", encoding="utf-8") as f:
            json.dump(payload, f, indent=2, ensure_ascii=False)

        running_total += len(exercises)
        print(f"[GENERATED] {file_name:<26} count={len(exercises):>3} | running_total={running_total}")

        home_count = sum(1 for e in exercises if e["location"] in ("home", "office", "travel"))
        gym_count = sum(1 for e in exercises if e["location"] == "gym")
        category_meta.append({
            "id": slug,
            "title": title,
            "file": file_name,
            "count": len(exercises),
            "homeCount": home_count,
            "gymCount": gym_count,
        })

        # Compact lightweight search index entry for instant offline search (<5ms)
        for e in exercises:
            search_index.append({
                "id": e["id"],
                "n": e["name"],
                "a": e["aliases"],
                "c": slug,
                "pm": e["primaryMuscles"],
                "eq": e["equipment"],
                "loc": e["location"],
                "d": e["difficulty"],
                "t": e["type"],
                "cal": e["caloriesPerMinute"],
                "tpl": e["animation"]["template"],
                "prop": e["animation"]["equipmentProp"],
                "tags": e["tags"],
            })

    index_payload = {
        "schemaVersion": 1,
        "totalExercises": running_total,
        "categoryCount": len(category_meta),
        "categories": category_meta,
        "searchIndex": search_index,
    }
    index_path = os.path.join(OUT_DIR, "index.json")
    with open(index_path, "w", encoding="utf-8") as f:
        json.dump(index_payload, f, separators=(",", ":"), ensure_ascii=False)

    print(f"\n[DONE] Wrote {len(category_meta)} category files + index.json ({running_total} total exercises)")

if __name__ == "__main__":
    main()

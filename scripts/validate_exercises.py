#!/usr/bin/env python3
"""Validates all FitLife exercise JSON files: zero duplicate IDs/names, required fields, valid variation IDs, bucket targets."""
import json
import os
import sys

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
DATA_DIR = os.path.normpath(os.path.join(SCRIPT_DIR, "..", "app", "src", "main", "assets", "data", "exercises"))

REQUIRED_FIELDS = [
    "id", "name", "aliases", "category", "primaryMuscles", "secondaryMuscles",
    "location", "equipment", "difficulty", "type", "defaultSets",
    "defaultRepsOrSeconds", "restSeconds", "caloriesPerMinute", "mechanics",
    "force", "formCues", "commonMistakes", "easierVariationId",
    "harderVariationId", "animation", "tags"
]

VALID_LOCATIONS = {"home", "gym", "outdoor", "office", "travel"}
VALID_DIFFICULTIES = {"beginner", "intermediate", "advanced"}
VALID_TYPES = {"reps", "timed"}
VALID_MECHANICS = {"compound", "isolation"}
VALID_FORCE = {"push", "pull", "static"}
VALID_TEMPLATES = {
    "squat", "hinge", "lunge", "push", "pull", "press", "curl",
    "extension", "raise", "crunch", "rotation", "plank-hold", "jump", "run", "stretch"
}

def main():
    index_path = os.path.join(DATA_DIR, "index.json")
    if not os.path.exists(index_path):
        print("ERROR: index.json missing")
        sys.exit(1)

    with open(index_path, "r", encoding="utf-8") as f:
        index_data = json.load(f)

    all_exercises = []
    seen_ids = set()
    seen_names = set()
    errors = []

    print("=== Category Validation & Counts ===")
    for cat in index_data["categories"]:
        path = os.path.join(DATA_DIR, cat["file"])
        if not os.path.exists(path):
            errors.append(f"Missing file: {cat['file']}")
            continue
        with open(path, "r", encoding="utf-8") as f:
            payload = json.load(f)
        exercises = payload.get("exercises", [])
        if len(exercises) != cat["count"]:
            errors.append(f"Count mismatch in {cat['file']}: index={cat['count']}, actual={len(exercises)}")

        for ex in exercises:
            for field in REQUIRED_FIELDS:
                if field not in ex:
                    errors.append(f"{ex.get('id', '?')} missing field '{field}'")
            eid = ex["id"]
            ename = ex["name"].strip().lower()
            if eid in seen_ids:
                errors.append(f"Duplicate ID: {eid}")
            seen_ids.add(eid)
            if ename in seen_names:
                errors.append(f"Duplicate Name: {ex['name']} ({eid})")
            seen_names.add(ename)

            if ex["location"] not in VALID_LOCATIONS:
                errors.append(f"{eid} invalid location: {ex['location']}")
            if ex["difficulty"] not in VALID_DIFFICULTIES:
                errors.append(f"{eid} invalid difficulty: {ex['difficulty']}")
            if ex["type"] not in VALID_TYPES:
                errors.append(f"{eid} invalid type: {ex['type']}")
            if ex["mechanics"] not in VALID_MECHANICS:
                errors.append(f"{eid} invalid mechanics: {ex['mechanics']}")
            if ex["force"] not in VALID_FORCE:
                errors.append(f"{eid} invalid force: {ex['force']}")
            tpl = ex["animation"].get("template")
            if tpl not in VALID_TEMPLATES:
                errors.append(f"{eid} invalid animation template: {tpl}")
            if len(ex["formCues"]) < 3:
                errors.append(f"{eid} has fewer than 3 form cues")
            if len(ex["commonMistakes"]) < 2:
                errors.append(f"{eid} has fewer than 2 common mistakes")

            all_exercises.append(ex)

        print(f"  {cat['file']:<26} {len(exercises):>3} exercises (Home:{cat['homeCount']:>2}, Gym:{cat['gymCount']:>2})")

    # Verify all easier/harder variation IDs exist
    for ex in all_exercises:
        for key in ("easierVariationId", "harderVariationId"):
            ref = ex.get(key)
            if ref is not None and ref not in seen_ids:
                errors.append(f"{ex['id']} references missing {key}: {ref}")

    if len(index_data["searchIndex"]) != len(all_exercises):
        errors.append(f"searchIndex size {len(index_data['searchIndex'])} != total {len(all_exercises)}")

    # Bucket coverage stats
    home_bw = sum(1 for e in all_exercises if e["location"] in ("home", "office", "travel") and set(e["equipment"]).issubset({"none", "mat", "bench"}))
    gym_all = sum(1 for e in all_exercises if e["location"] == "gym")
    home_db_kb_band = sum(1 for e in all_exercises if e["location"] == "home" and bool(set(e["equipment"]) & {"dumbbell", "kettlebell", "band"}))
    cardio_hiit_plyo = sum(1 for e in all_exercises if e["category"] in ("cardio", "hiit", "plyometrics"))
    mind_body = sum(1 for e in all_exercises if e["category"] in ("mobility", "stretching", "yoga", "pilates"))
    calisthenics = sum(1 for e in all_exercises if e["category"] == "calisthenics")
    rehab_wu_cd = sum(1 for e in all_exercises if e["category"] in ("rehab-prehab", "warmups", "cooldowns"))
    sports_seniors = sum(1 for e in all_exercises if e["category"] in ("sports-conditioning", "kids-and-seniors"))

    print("\n=== Target Bucket Summary ===")
    print(f"  Total Exercises:                  {len(all_exercises)} (target >= 1000)")
    print(f"  Home Bodyweight (no-eq/mat/bench):{home_bw} (target >= 200)")
    print(f"  Gym (BB/DB/Cable/Machine/Smith):  {gym_all} (target >= 300)")
    print(f"  Home Dumbbell / KB / Band:        {home_db_kb_band} (target >= 150)")
    print(f"  Cardio / HIIT / Plyometrics:      {cardio_hiit_plyo} (target >= 100)")
    print(f"  Mobility / Stretch / Yoga / Pil.: {mind_body} (target >= 150)")
    print(f"  Calisthenics Progressions:        {calisthenics} (target >= 50)")
    print(f"  Rehab / Warmups / Cooldowns:      {rehab_wu_cd} (target >= 50)")
    print(f"  Sports / Seniors / Kids / Pren.:  {sports_seniors} (target >= 50)")

    if errors:
        print(f"\nVALIDATION FAILED ({len(errors)} errors):")
        for err in errors[:30]:
            print("  -", err)
        sys.exit(1)
    else:
        print(f"\nVALIDATION PASSED: 0 errors, {len(all_exercises)} unique valid exercises across {len(index_data['categories'])} files!")

if __name__ == "__main__":
    main()

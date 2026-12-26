#!/usr/bin/env python3
"""Core schema helpers for the FitLife 1000+ Exercise Library."""
import re

CUES_BY_TEMPLATE = {
    "push": [
        "Set shoulders down and back before pressing",
        "Keep elbows around 45 degrees from torso",
        "Control the lowering phase for 2 seconds",
        "Exhale powerfully as you drive to lockout"
    ],
    "press": [
        "Brace your core and squeeze glutes to protect the lower back",
        "Press smoothly without flaring ribs upward",
        "Keep wrists stacked directly above elbows",
        "Lower under full control to starting depth"
    ],
    "pull": [
        "Initiate the movement by retracting your shoulder blades",
        "Pull with elbows toward your hips, not just your hands",
        "Pause briefly at peak contraction",
        "Extend arms smoothly without losing shoulder tension"
    ],
    "squat": [
        "Brace your midsection and keep chest proud",
        "Track knees over the second and third toes",
        "Sit hips down and back while keeping heels grounded",
        "Drive through mid-foot to stand tall"
    ],
    "hinge": [
        "Maintain a neutral spine from head to tailbone",
        "Push hips backward with soft, stable knees",
        "Keep weight close to your shins and thighs",
        "Drive hips forward and squeeze glutes at the top"
    ],
    "lunge": [
        "Keep torso tall and core braced throughout",
        "Lower back knee gently toward the floor under control",
        "Keep front knee aligned with your front foot",
        "Push firmly through the front heel to return"
    ],
    "curl": [
        "Pin upper arms quietly beside your ribs",
        "Curl smoothly without swinging your torso",
        "Squeeze hard at the top for a full beat",
        "Lower slowly through the full range of motion"
    ],
    "extension": [
        "Stabilize upper arms so only the target joint moves",
        "Extend smoothly to a strong contraction",
        "Keep shoulders relaxed away from your ears",
        "Control the return without bouncing"
    ],
    "raise": [
        "Lift with soft elbows and controlled tempo",
        "Stop at shoulder or target height without shrugging",
        "Pause briefly at the top of each repetition",
        "Lower slowly to maintain continuous tension"
    ],
    "crunch": [
        "Exhale as you curl ribs toward your pelvis",
        "Keep lower back anchored and neck relaxed",
        "Focus on controlled abdominal contraction over speed",
        "Lower slowly without collapsing onto the floor"
    ],
    "rotation": [
        "Pivot from the thoracic spine while stabilizing hips",
        "Brace your core throughout the rotational arc",
        "Move smoothly with control in both directions",
        "Exhale sharply through the working twist"
    ],
    "plank-hold": [
        "Form one straight line from head through heels",
        "Press firmly into the floor to engage shoulders",
        "Squeeze glutes and brace abs like taking a light punch",
        "Breathe steadily without letting hips sag"
    ],
    "jump": [
        "Load hips and arms together before takeoff",
        "Extend ankles, knees, and hips explosively",
        "Land softly on mid-foot with bent knees",
        "Reset balance cleanly before the next rep"
    ],
    "run": [
        "Stay tall with a slight forward athletic lean",
        "Drive knees and arms rhythmically in opposition",
        "Land lightly under your center of mass",
        "Maintain steady, controlled breathing"
    ],
    "stretch": [
        "Ease gently into a comfortable tension, never sharp pain",
        "Take slow nasal inhales and long relaxing exhales",
        "Keep surrounding joints relaxed and aligned",
        "Deepen slightly on each exhale as muscles release"
    ]
}

MISTAKES_BY_TEMPLATE = {
    "push": ["Letting hips sag or lower back arch", "Flaring elbows straight out to 90 degrees", "Bouncing rapidly at the bottom"],
    "press": ["Hyperextending the lower back at lockout", "Shrugging shoulders up toward the ears", "Cutting range of motion short"],
    "pull": ["Using lower-back momentum to swing weight", "Shrugging shoulders instead of depressing scapulae", "Rushing the lowering phase"],
    "squat": ["Allowing knees to cave inward", "Heels lifting off the floor", "Rounding the lower back at bottom depth"],
    "hinge": ["Rounding the lumbar spine under load", "Bending knees too much like a squat", "Overarching the back at lockout"],
    "lunge": ["Front knee collapsing inward", "Slamming the trailing knee into the floor", "Leaning excessively forward"],
    "curl": ["Swinging hips and shoulders for momentum", "Letting elbows drift far forward", "Dropping the weight too fast"],
    "extension": ["Flaring elbows outward during lockout", "Using body swing instead of joint isolation", "Snapping joints aggressively"],
    "raise": ["Heaving weight up with lower-back momentum", "Elevating traps and shrugging shoulders", "Dropping arms with gravity"],
    "crunch": ["Pulling aggressively on the back of the neck", "Using hip momentum instead of abs", "Holding breath throughout the set"],
    "rotation": ["Twisting recklessly from the lower back", "Allowing knees to cave during pivots", "Rushing without end-range control"],
    "plank-hold": ["Letting hips drop toward the floor", "Piking hips too high above shoulder line", "Holding breath and tensing the neck"],
    "jump": ["Landing stiff-legged with loud impact", "Knees buckling inward on takeoff or landing", "Rounding back during loading"],
    "run": ["Heel-striking heavily in front of the body", "Hunching shoulders upward", "Sloppy foot placement when fatigued"],
    "stretch": ["Bouncing aggressively into tight tissue", "Holding breath instead of relaxing", "Forcing through sharp joint pain"]
}

PROP_FROM_EQUIPMENT = {
    "dumbbell": "dumbbell",
    "barbell": "barbell",
    "kettlebell": "dumbbell",
    "band": "band",
    "bench": "bench",
    "pull-up bar": "pull_up_bar",
    "mat": "mat",
    "cable": "band",
    "machine": "bench",
    "trx": "band",
    "medicine ball": "dumbbell",
    "stability ball": "mat",
    "none": "none",
}

def slugify(text: str) -> str:
    s = re.sub(r"[^a-z0-9]+", "_", text.lower()).strip("_")
    return s

def pick_prop(equipment_list):
    for eq in equipment_list:
        if eq in PROP_FROM_EQUIPMENT and PROP_FROM_EQUIPMENT[eq] != "none":
            return PROP_FROM_EQUIPMENT[eq]
    return "none"

def make_exercise(
    category: str,
    name: str,
    primary: list,
    secondary: list,
    location: str,
    equipment: list,
    difficulty: str,
    ex_type: str,
    sets: int,
    reps_or_sec: int,
    rest: int,
    cal_per_min: float,
    mechanics: str,
    force: str,
    template: str,
    tags: list,
    aliases: list = None,
    stance: str = "standard",
    grip: str = "standard",
    range_scale: float = 1.0,
    tempo: str = "2-1-2",
    view: str = "side",
    custom_cues: list = None,
    custom_mistakes: list = None,
    id_override: str = None,
    image_url: str = "",
    lottie_url: str = "",
    video_url: str = "",
):
    ex_id = id_override or f"{category.replace('-', '_')}_{slugify(name)}"
    clean_tags = sorted(set(tags + [category, location, difficulty, ex_type]))
    if equipment == ["none"]:
        clean_tags = sorted(set(clean_tags + ["no-equipment", "bodyweight"]))
    return {
        "id": ex_id,
        "name": name,
        "aliases": aliases or [],
        "category": category,
        "primaryMuscles": primary,
        "secondaryMuscles": secondary,
        "location": location,
        "equipment": equipment,
        "difficulty": difficulty,
        "type": ex_type,
        "defaultSets": sets,
        "defaultRepsOrSeconds": reps_or_sec,
        "restSeconds": rest,
        "caloriesPerMinute": round(float(cal_per_min), 1),
        "mechanics": mechanics,
        "force": force,
        "formCues": custom_cues or CUES_BY_TEMPLATE.get(template, CUES_BY_TEMPLATE["push"]),
        "commonMistakes": custom_mistakes or MISTAKES_BY_TEMPLATE.get(template, MISTAKES_BY_TEMPLATE["push"]),
        "easierVariationId": None,
        "harderVariationId": None,
        "animation": {
            "engine": "skeleton",
            "template": template,
            "stanceWidth": stance,
            "grip": grip,
            "rangeScale": range_scale,
            "tempo": tempo,
            "defaultView": view,
            "equipmentProp": pick_prop(equipment),
            "imageUrl": image_url,
            "lottieUrl": lottie_url,
            "videoUrl": video_url
        },
        "tags": clean_tags
    }

def link_progressions(exercises: list):
    """Automatically link easier/harder variation IDs within each category by difficulty tier & movement template."""
    diff_rank = {"beginner": 0, "intermediate": 1, "advanced": 2}
    by_template = {}
    for ex in exercises:
        tpl = ex["animation"]["template"]
        by_template.setdefault(tpl, []).append(ex)

    for tpl, group in by_template.items():
        group_sorted = sorted(group, key=lambda x: (diff_rank.get(x["difficulty"], 1), x["name"]))
        n = len(group_sorted)
        for i, ex in enumerate(group_sorted):
            if i > 0:
                ex["easierVariationId"] = group_sorted[i - 1]["id"]
            if i < n - 1:
                ex["harderVariationId"] = group_sorted[i + 1]["id"]
    return exercises

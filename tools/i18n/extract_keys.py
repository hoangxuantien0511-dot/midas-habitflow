import io, re, glob, json, os

files = glob.glob('app/src/main/java/com/midas/habitflow/**/*.kt', recursive=True)
keys = set()
pat = re.compile(r'(?:\btr|\.t)\(\s*"((?:[^"\\]|\\.)*)"')
for f in files:
    s = io.open(f, encoding='utf-8').read()
    for m in pat.finditer(s):
        raw = m.group(1)
        if '\\' in raw:
            raw = raw.replace('\\n', '\n').replace('\\"', '"').replace('\\\\', '\\')
        keys.add(raw)
keys.add("Bonus slot unlocked — {0} added!")
keys.add("You can pick up to {0} habits for now.")
for k in ["this week", "Wins only", "Tune up", "Upgrade", "Default language"]:
    keys.add(k)
# Lookup-only strings: constants passed through variables / ViewModel messages mapped at the UI.
for k in [
    # quick picks + onboarding goals + category labels (BentoChoiceChip / tr(variable))
    "Drink water", "Walk for 5 minutes", "Read 10 pages", "Stretch", "Journal",
    "No doomscrolling", "Skincare", "Make my bed",
    "Feel healthier", "Focus better", "Build a routine", "Just exploring",
    "Hydration", "Movement", "Learning", "Mobility", "Mindset", "Focus", "Morning",
    "Wellbeing", "Energy", "Growth", "Sleep",
    # paywall benefits
    "Unlimited habits", "Full check-in history & insights", "Ad-free experience",
    "Priority access to new features",
    # ViewModel messages (localized via localizedMessage)
    "Couldn't save your check-in. Try again.", "Couldn't archive this habit. Try again.",
    "Couldn't delete this habit. Try again.", "Couldn't save this look. Try again.",
    "Couldn't add that habit. Try again.",
    "Couldn't save the reminder. Try again.",
    "Watch the full video to unlock today's bonus slot.",
    "No video available right now. Try again or go Pro.",
    "Type a habit name first.",
    "HabitFlow Pro demo is already active on this device.",
    "No previous demo purchase found on this device.",
    "Demo reset. You're back on the Free plan.",
    "Remote config refreshed from Firebase.",
    "Config refreshed. Using local defaults (Firebase not configured in this build).",
    "Couldn't refresh remote config. Keeping current values.",
]:
    keys.add(k)
keys = sorted(keys)
print(len(keys))
for k in keys:
    print(repr(k))
os.makedirs('tools/i18n', exist_ok=True)
json.dump(keys, io.open('tools/i18n/keys.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)

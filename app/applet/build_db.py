import sqlite3
import json
import os

db_path = "app/src/main/assets/quran.db"
os.makedirs(os.path.dirname(db_path), exist_ok=True)

if os.path.exists(db_path):
    os.remove(db_path)

conn = sqlite3.connect(db_path)
cursor = conn.cursor()

cursor.executescript("""
CREATE TABLE surahs (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    en_name TEXT NOT NULL,
    ayahs_count INTEGER NOT NULL
);

CREATE TABLE verses (
    id INTEGER PRIMARY KEY,
    surah_id INTEGER NOT NULL,
    number INTEGER NOT NULL,
    glyph_number TEXT NOT NULL,
    text TEXT NOT NULL,
    simple_text TEXT NOT NULL,
    page INTEGER NOT NULL,
    juz INTEGER NOT NULL,
    rub INTEGER NOT NULL
);

CREATE INDEX idx_verses_page ON verses(page);
CREATE INDEX idx_verses_juz ON verses(juz);
CREATE INDEX idx_verses_surah_ayah ON verses(surah_id, number);
""")

print("Loading chapters from hafsChapters_v3-0.json...")
with open("hafsChapters_v3-0.json", "r", encoding="utf-8") as f:
    chapters = json.load(f)

for ch in chapters:
    cursor.execute(
        "INSERT INTO surahs VALUES (?, ?, ?, ?)",
        (ch["id"], ch["name"], ch["en_name"], ch["ayahs_count"])
    )

print("Loading verses from hafsVerses_v3.0.json...")
with open("hafsVerses_v3.0.json", "r", encoding="utf-8") as f:
    verses = json.load(f)

for v in verses:
    # text and simple_text are lists of words in the user JSON
    text_str = " ".join(v["text"])
    simple_str = " ".join(v["simple_text"])
    glyph_no = v.get("glyph_no", f"﴿{v['number']}﴾")
    page = v.get("page", 1)
    juz = v.get("juz", 1)
    rub = v.get("rub", 1)

    cursor.execute(
        "INSERT INTO verses VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        (v["id"], v["surah_id"], v["number"], glyph_no, text_str, simple_str, page, juz, rub)
    )

conn.commit()
conn.close()
print("Successfully generated quran.db from user JSON files!")

import sqlite3
import json
import urllib.request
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

print("Fetching Quran JSON from CDN...")
url = "https://cdn.jsdelivr.net/npm/quran-json@3.1.2/dist/quran.json"
try:
    req = urllib.request.urlopen(url)
    data = json.loads(req.read().decode('utf-8'))
    
    verse_id = 1
    for surah in data:
        s_id = surah.get('id', surah.get('number'))
        s_name = surah.get('name', '')
        s_en_name = surah.get('transliteration', surah.get('englishName', ''))
        ayahs = surah.get('verses', surah.get('ayahs', []))
        s_count = len(ayahs)
        
        cursor.execute("INSERT INTO surahs VALUES (?, ?, ?, ?)", (s_id, s_name, s_en_name, s_count))
        
        for idx, ayah in enumerate(ayahs):
            v_num = idx + 1
            v_text = ayah.get('text', '')
            
            def simple_normalize(t):
                import re
                t = re.sub(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed]', '', t)
                t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
                t = t.replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
                return t

            v_simple = simple_normalize(v_text)
            page = 1
            juz = 1
            rub = 1
            
            glyph_number = f"﴿{v_num}﴾"
            
            cursor.execute("INSERT INTO verses VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                           (verse_id, s_id, v_num, glyph_number, v_text, v_simple, page, juz, rub))
            verse_id += 1
            
    conn.commit()
    print(f"Successfully generated quran.db with {verse_id - 1} verses.")
except Exception as e:
    print(f"Error generating quran.db: {e}")
finally:
    conn.close()

import os
from fontTools.ttLib import TTFont

def convert_woff_to_ttf(woff_path, ttf_path):
    try:
        font = TTFont(woff_path)
        font.flavor = None
        font.save(ttf_path)
        print(f"Successfully converted {woff_path} to {ttf_path}")
    except Exception as e:
        print(f"Error converting {woff_path}: {e}")

os.makedirs("app/src/main/res/font", exist_ok=True)
convert_woff_to_ttf("SurahNames.woff", "app/src/main/res/font/surah_names.ttf")
convert_woff_to_ttf("Uthmanic.woff", "app/src/main/res/font/uthmanic.ttf")

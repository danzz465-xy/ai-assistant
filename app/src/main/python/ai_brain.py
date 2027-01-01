import json
import re
import requests

GEMINI_KEY = ""
GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"

APP_ALIAS = {
    "wa": "com.whatsapp",
    "whatsapp": "com.whatsapp",
    "wa business": "com.whatsapp.w4b",
    "ig": "com.instagram.android",
    "instagram": "com.instagram.android",
    "tiktok": "com.zhiliaoapp.musically",
    "pubg": "com.tencent.ig",
    "ml": "com.mobile.legends",
    "mobile legends": "com.mobile.legends",
    "youtube": "com.google.android.youtube",
    "yt": "com.google.android.youtube",
    "chrome": "com.android.chrome",
    "browser": "com.android.chrome",
    "spotify": "com.spotify.music",
}

def _find_app(name: str):
    key = name.strip().lower()
    if key in APP_ALIAS:
        return APP_ALIAS[key], key
    for alias, pkg in APP_ALIAS.items():
        if alias in key or key in alias:
            return pkg, alias
    return None, key

def _gemini(prompt: str) -> str:
    if not GEMINI_KEY or GEMINI_KEY.startswith("ISI_"):
        return "API key Gemini belum diisi."
    try:
        r = requests.post(
            f"{GEMINI_URL}?key={GEMINI_KEY}",
            json={"contents": [{"parts": [{"text": prompt}]}]},
            timeout=15,
        )
        if r.status_code != 200:
            return f"Gemini error HTTP {r.status_code}: {r.text[:200]}"
        j = r.json()
        return j["candidates"][0]["content"]["parts"][0]["text"].strip()
    except Exception as e:
        return f"AI error: {e}"

def handle(text: str) -> str:
    t = (text or "").strip()
    low = t.lower()

    m = re.search(r"(?:buka

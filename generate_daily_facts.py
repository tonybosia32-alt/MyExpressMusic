import os
import json
import time
import requests
import google.generativeai as genai
from datetime import datetime

# Configure Gemini
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
genai.configure(api_key=GEMINI_API_KEY)
model = genai.GenerativeModel("gemini-1.5-flash")

TARGET_COUNT = 200
BATCH_SIZE = 25

BATCH_THEMES = [
    "On This Day & historic music milestones",
    "Iconic vocalists, songwriters & studio legends",
    "Global chart breakthroughs & cross-cultural hits",
    "Pacific Island & Melanesian music traditions",
    "Asian pop, rock, classical & electronic pioneers",
    "Gospel, soul, blues & sacred vocal traditions",
    "Synthesizers, recording gear, formats & audio tech",
    "Deep cuts, unlikely collaborations & behind-the-scenes trivia",
]


def get_wikipedia_events():
    """Fetches 'On this day' events from Wikipedia."""
    today = datetime.now()
    month = today.strftime("%m")
    day = today.strftime("%d")
    url = f"https://en.wikipedia.org/api/rest_v1/feed/onthisday/all/{month}/{day}"

    try:
        response = requests.get(
            url,
            headers={"User-Agent": "TitanMusicPlayerBot/1.0"},
            timeout=15,
        )
        response.raise_for_status()
        data = response.json()

        # We prefer 'selected' events or 'events'
        events = data.get("selected", []) + data.get("events", [])
        # Filter for music-related events if possible, or just take the top ones
        return events[:10]
    except Exception as e:
        print(f"Error fetching Wikipedia data: {e}")
        return []


def parse_json_payload(raw_text):
    """Extracts and parses JSON from a model response."""
    content = (raw_text or "").strip()
    if "```json" in content:
        content = content.split("```json", 1)[1].split("```", 1)[0].strip()
    elif "```" in content:
        content = content.split("```", 1)[1].split("```", 1)[0].strip()
    return json.loads(content)


def generate_music_stories_batch(wiki_events, count=25, start_id=1, theme=""):
    wiki_context = "\n".join([e.get("text", "") for e in wiki_events if e.get("text")])
    end_id = start_id + count - 1
    today_str = datetime.now().strftime("%Y-%m-%d")

    prompt = f"""
    You are a music historian and curator for "Titan Music Player".
    Your task is to generate {count} daily music-related "Did You Know?" stories.

    Current Date: {today_str}
    Batch Theme: {theme or "General global music mix"}
    Wikipedia "On This Day" context (use this for inspiration if applicable, but ensure a mix of categories):
    {wiki_context}

    Requirements:
    1. Output MUST be valid JSON.
    2. Generate EXACTLY {count} distinct stories with sequential 'id' values from {start_id} to {end_id}.
    3. Categories should vary (e.g., "On This Day", "Legends", "Global Hits", "Pacific Sounds", "Gospel", "Tech & Gear").
    4. Each story needs:
       - 'id': Integer ({start_id} through {end_id})
       - 'category': Short string
       - 'hook': A catchy "Did you know...?" question (max 100 chars)
       - 'story': A detailed 2-3 sentence explanation.
       - 'bonusFact': A single sentence extra nugget.
    5. Maintain a professional yet engaging "Cyberpunk" enthusiast tone.
    6. Focus on a global perspective including Asian, Pacific, and Gospel music where relevant.

    JSON Structure:
    {{
      "date": "{today_str}",
      "stories": [ ... ]
    }}
    """

    response = model.generate_content(prompt)
    parsed = parse_json_payload(response.text)
    stories = parsed.get("stories", [])
    if not isinstance(stories, list):
        raise ValueError("Model response 'stories' was not a list")
    return stories


def main():
    today_str = datetime.now().strftime("%Y-%m-%d")
    wiki_events = get_wikipedia_events()
    all_stories = []

    for idx, theme in enumerate(BATCH_THEMES):
        needed = min(BATCH_SIZE, TARGET_COUNT - len(all_stories))
        if needed <= 0:
            break

        for attempt in range(1, 3):
            try:
                batch = generate_music_stories_batch(
                    wiki_events=wiki_events,
                    count=needed,
                    start_id=len(all_stories) + 1,
                    theme=theme,
                )
                for item in batch:
                    if len(all_stories) >= TARGET_COUNT:
                        break
                    if isinstance(item, dict) and item.get("hook") and item.get("story"):
                        item["id"] = len(all_stories) + 1
                        all_stories.append(item)

                print(f"Batch {idx + 1} completed: {len(all_stories)}/{TARGET_COUNT} stories")
                break
            except Exception as e:
                print(f"Batch {idx + 1} attempt {attempt} failed: {e}")
                time.sleep(2)

        if len(all_stories) < TARGET_COUNT and idx < len(BATCH_THEMES) - 1:
            time.sleep(1.5)

    if all_stories:
        facts = {
            "date": today_str,
            "stories": all_stories,
        }
        with open("daily_facts.json", "w", encoding="utf-8") as f:
            json.dump(facts, f, indent=2, ensure_ascii=False)
        print(f"Successfully generated daily_facts.json with {len(all_stories)} stories")
    else:
        print("Failed to generate facts: no stories returned")
        # Create a basic fallback so the workflow doesn't just break the file
        fallback = {
            "date": today_str,
            "stories": [
                {
                    "id": 1,
                    "category": "History",
                    "hook": "Did you know that the first ever CD pressed was ABBA's 'The Visitors'?",
                    "story": "Commercial CD production began in August 1982. The first album to be manufactured was ABBA's 'The Visitors', though Billy Joel's '52nd Street' was the first to hit the market.",
                    "bonusFact": "The CD was co-developed by Philips and Sony.",
                }
            ],
        }
        with open("daily_facts.json", "w", encoding="utf-8") as f:
            json.dump(fallback, f, indent=2, ensure_ascii=False)


if __name__ == "__main__":
    main()

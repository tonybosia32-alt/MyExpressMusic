import os
import json
import requests
import google.generativeai as genai
from datetime import datetime

# Configure Gemini
GENIMINI_API_KEY = os.getenv("GEMINI_API_KEY")
genai.configure(api_key=GENIMINI_API_KEY)
model = genai.GenerativeModel('gemini-1.5-flash')

def get_wikipedia_events():
    """Fetches 'On this day' events from Wikipedia."""
    today = datetime.now()
    month = today.strftime("%m")
    day = today.strftime("%d")
    url = f"https://en.wikipedia.org/api/rest_v1/feed/onthisday/all/{month}/{day}"

    try:
        response = requests.get(url, headers={'User-Agent': 'TitanMusicPlayerBot/1.0'})
        data = response.json()

        # We prefer 'selected' events or 'events'
        events = data.get('selected', []) + data.get('events', [])
        # Filter for music-related events if possible, or just take the top ones
        return events[:10]
    except Exception as e:
        print(f"Error fetching Wikipedia data: {e}")
        return []

def generate_music_stories(wiki_events):
    wiki_context = "\n".join([e.get('text', '') for e in wiki_events])

    prompt = f"""
    You are a music historian and curator for "Titan Music Player".
    Your task is to generate 5 daily music-related "Did You Know?" stories.

    Current Date: {datetime.now().strftime("%Y-%m-%d")}
    Wikipedia "On This Day" context (use this for inspiration if applicable, but ensure a mix of categories):
    {wiki_context}

    Requirements:
    1. Output MUST be valid JSON.
    2. Categories should vary (e.g., "On This Day", "Legends", "Global Hits", "Pacific Sounds", "Gospel", "Tech & Gear").
    3. Each story needs:
       - 'id': Integer (unique for today)
       - 'category': Short string
       - 'hook': A catchy "Did you know...?" question (max 100 chars)
       - 'story': A detailed 2-3 sentence explanation.
       - 'bonusFact': A single sentence extra nugget.
    4. Maintain a professional yet engaging "Cyberpunk" enthusiast tone.
    5. Focus on a global perspective including Asian, Pacific, and Gospel music where relevant.

    JSON Structure:
    {{
      "date": "{datetime.now().strftime("%Y-%m-%d")}",
      "stories": [ ... ]
    }}
    """

    response = model.generate_content(prompt)

    # Extract JSON from response
    content = response.text.strip()
    if "```json" in content:
        content = content.split("```json")[1].split("```")[0].strip()

    return json.loads(content)

def main():
    try:
        wiki_events = get_wikipedia_events()
        facts = generate_music_stories(wiki_events)

        with open("daily_facts.json", "w") as f:
            json.dump(facts, f, indent=2)

        print("Successfully generated daily_facts.json")
    except Exception as e:
        print(f"Failed to generate facts: {e}")
        # Create a basic fallback so the workflow doesn't just break the file
        fallback = {
            "date": datetime.now().strftime("%Y-%m-%d"),
            "stories": [
                {
                    "id": 1,
                    "category": "History",
                    "hook": "Did you know that the first ever CD pressed was ABBA's 'The Visitors'?",
                    "story": "Commercial CD production began in August 1982. The first album to be manufactured was ABBA's 'The Visitors', though Billy Joel's '52nd Street' was the first to hit the market.",
                    "bonusFact": "The CD was co-developed by Philips and Sony."
                }
            ]
        }
        with open("daily_facts.json", "w") as f:
            json.dump(fallback, f, indent=2)

if __name__ == "__main__":
    main()

from flask import Flask, jsonify
import random

app = Flask(__name__)

SONGS = [
    {
        "id": "1",
        "title": "Neon Lights",
        "artist": "Aurora Lane",
        "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
    },
    {
        "id": "2",
        "title": "Midnight Drive",
        "artist": "Echo City",
        "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
    },
    {
        "id": "3",
        "title": "Waves Apart",
        "artist": "Blue Harbor",
        "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
    },
    {
        "id": "4",
        "title": "Golden Skies",
        "artist": "Luna Vale",
        "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
    },
    {
        "id": "5",
        "title": "Afterglow",
        "artist": "North Signal",
        "url": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
    },
]

@app.get("/")
def health():
    return jsonify({
        "status": "ok",
        "message": "Music API is running"
    })


@app.get("/songs/new")
def get_new_song():
    song = random.choice(SONGS)
    return jsonify(song)


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)
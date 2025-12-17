from elevenlabs.client import ElevenLabs

# Test ElevenLabs API connection
client = ElevenLabs(
    api_key="sk_a0889d44a6512014c6143135187c819ba91bea8385e388fd"
)

try:
    print("Testing ElevenLabs API...")
    print("\n1. Fetching available voices...")
    voices = client.voices.get_all()
    
    if voices.voices:
        print(f"SUCCESS! Found {len(voices.voices)} voices")
        print("\nAvailable voices:")
        for voice in voices.voices[:5]:
            print(f"  - {voice.name} (ID: {voice.voice_id})")
    else:
        print("No voices found")
    
    print("\n2. Testing text-to-speech...")
    audio = client.text_to_speech.convert(
        text="Hello! This is a test.",
        voice_id="21m00Tcm4TlvDq8ikWAM",
        model_id="eleven_multilingual_v2",
    )
    
    with open("test_audio.mp3", "wb") as f:
        for chunk in audio:
            f.write(chunk)
    
    print("SUCCESS! Audio generated and saved to test_audio.mp3")
    print("\nElevenLabs API is working correctly!")
    
except Exception as e:
    print(f"\nERROR: {e}")
    print("\nPossible issues:")
    print("  - API key is invalid or expired")
    print("  - Free tier quota exceeded")
    print("  - Network connection issue")

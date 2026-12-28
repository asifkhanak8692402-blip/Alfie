# ALFIE — Personal AI Assistant

A mobile-friendly personal AI chat app powered by the OpenAI Responses API.

## Features
- Mobile-friendly chat interface
- Persistent conversation context through OpenAI Conversations
- Optional browser voice input (browser support varies)
- Spoken replies using browser text-to-speech
- Optional private access code
- Render deployment configuration

## Deploy on Render
1. Create a new **Web Service** and connect this repository.
2. Render detects `render.yaml`; use Node runtime.
3. Add environment variables in Render:
   - `OPENAI_API_KEY`: your secret OpenAI API key
   - `ALFIE_ACCESS_CODE`: choose a private passcode (recommended)
   - `OPENAI_MODEL`: `gpt-6-luna` by default
4. Deploy. Open the Render URL on your phone.

Never put the OpenAI API key in GitHub or in the browser. The app sends it only from the server.

## Local development
Requires Node.js 20+.
```sh
npm install
OPENAI_API_KEY=your_key npm start
```

Open http://localhost:3000.

## Notes
- OpenAI API usage is billed separately from a ChatGPT subscription.
- Voice input depends on browser SpeechRecognition support; text-to-speech depends on browser support.
- Conversation history is held by the OpenAI Conversations API. The browser stores only the conversation ID and optional app access code.
- Render free instances may sleep when idle; this is not guaranteed 24/7 hosting.

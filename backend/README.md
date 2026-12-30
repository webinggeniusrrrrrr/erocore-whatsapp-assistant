# Erocore WhatsApp Assistant backend

This Vercel Node.js function proxies chat requests to Groq. The Groq key is read only from server environment variables and must never be committed to Git.

## Required Vercel environment variables

- `GROQ_API_KEY`: secret Groq API key.
- `APP_ACCESS_TOKEN`: long random bearer token shared with the Android app. Keep private.
- `GROQ_MODEL`: optional; defaults to `llama-3.3-70b-versatile`.

## Endpoint

`POST /api/chat`

Header: `Authorization: Bearer <APP_ACCESS_TOKEN>`

JSON body:
```json
{
  "messages": [
    { "role": "user", "content": "Hi, are you available tomorrow?" }
  ]
}
```

Response:
```json
{ "reply": "Hello! Yes, I may be available tomorrow. What time did you have in mind?" }
```

The function does not store conversation content. Only send message content to the AI provider when the account owner has chosen to use AI replies and understands that content is processed by Groq.

## Important limitations

This endpoint generates reply suggestions only. It does not connect to WhatsApp or send messages. Android notification access and WhatsApp's supported notification reply action are separate, device-dependent features. Do not enable automatic sending until tested carefully with trusted contacts.

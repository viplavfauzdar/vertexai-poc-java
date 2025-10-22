# Vertex AI Java Spring Boot POC ☁️🤖

A minimal **Spring Boot 3.3 + Java 21** proof of concept that connects to **Google Vertex AI Gemini** models via the official Java SDK.  
Deployable locally or on **Cloud Run** with full token tracking and diagnostic endpoints.

---

## 🧠 What It Does

- Connects to **Gemini 1.5** (Pro or Flash) on Vertex AI.
- Provides REST endpoints:
  - `POST /chat` — Chat with Gemini.
  - `GET /whoami` — Returns current project/location/model.
  - `GET /diag` — Verifies connectivity (“pong” test).
- Returns token usage per request (`inputTokens`, `outputTokens`, `totalTokens`).
- Deployable to Cloud Run using a minimal Dockerfile.
- Uses **Application Default Credentials** (ADC) — no API key required.

---

## 🏗️ Project Structure

```
vertexai-poc-java/
├── build.gradle.kts
├── settings.gradle.kts
├── src/main/java/com/example/poc/
│   ├── VertexAiPocApplication.java
│   └── VertexAiController.java
├── src/main/resources/application.yml
└── Dockerfile
```

---

## 🚀 Running Locally

### 1. Authenticate and set environment variables

```bash
gcloud auth application-default login
export PROJECT_ID=your-gcp-project
export LOCATION=us-central1
export MODEL_NAME=gemini-1.5-pro
```

### 2. Build and run

```bash
./gradlew clean bootRun
```

### 3. Test endpoints

```bash
# Chat
curl -s -X POST http://localhost:8080/chat \
  -H "Content-Type: application/json" \
  -d '{"query":"Hello Gemini!"}' | jq

# Diagnostics
curl -s http://localhost:8080/diag | jq
```

Expected `/diag` output:
```json
{
  "ok": true,
  "message": "ok",
  "projectId": "your-gcp-project",
  "location": "us-central1",
  "modelName": "gemini-1.5-pro",
  "sample": "pong"
}
```

---

## ☁️ Deploy to Cloud Run

### 1. Enable APIs
```bash
gcloud services enable aiplatform.googleapis.com run.googleapis.com
```

### 2. Create a service account
```bash
SA=vertexai-poc-java-sa
gcloud iam service-accounts create $SA
gcloud projects add-iam-policy-binding $PROJECT_ID \
  --member="serviceAccount:${SA}@${PROJECT_ID}.iam.gserviceaccount.com" \
  --role="roles/aiplatform.user"
gcloud projects add-iam-policy-binding $PROJECT_ID \
  --member="serviceAccount:${SA}@${PROJECT_ID}.iam.gserviceaccount.com" \
  --role="roles/logging.logWriter"
```

### 3. Build & deploy
```bash
gcloud builds submit --tag gcr.io/$PROJECT_ID/vertexai-poc-java
gcloud run deploy vertexai-poc-java \
  --image gcr.io/$PROJECT_ID/vertexai-poc-java \
  --service-account ${SA}@${PROJECT_ID}.iam.gserviceaccount.com \
  --set-env-vars PROJECT_ID=$PROJECT_ID,LOCATION=$LOCATION,MODEL_NAME=$MODEL_NAME \
  --allow-unauthenticated
```

### 4. Invoke remotely
```bash
URL=$(gcloud run services describe vertexai-poc-java --format='value(status.url)')
curl -s -X POST "$URL/chat" -H "Content-Type: application/json" \
  -d '{"query":"Hello from Cloud Run!"}' | jq
```

---

## 🧾 Example Response

```json
{
  "text": "Hi there! How can I help you today?",
  "inputTokens": 23,
  "outputTokens": 32,
  "totalTokens": 55
}
```

---

## 🛠️ Troubleshooting

| Problem | Likely Cause | Fix |
|----------|---------------|-----|
| `NOT_FOUND` error for model | Incorrect model name or region | Use `gemini-1.5-pro` or `gemini-1.5-flash` |
| `PERMISSION_DENIED` | Missing IAM role | Ensure SA has `roles/aiplatform.user` |
| `UNAUTHENTICATED` | ADC not configured | Run `gcloud auth application-default login` |
| Response empty | Model hit content filter | Adjust prompt or temperature |

---

## 🧩 Next Steps

- Add `/embed` endpoint for **Text Embedding 004**.
- Integrate **Vertex AI Vector Search** or **AlloyDB** for RAG.
- Deploy with **Cloud Run revisions + Cloud Logging**.
- Add **rate limiting & API key middleware** if exposed publicly.

---

## 📚 References

- [Vertex AI Generative SDK for Java](https://cloud.google.com/java/docs/reference/google-cloud-vertexai/latest/overview)
- [Gemini model docs](https://cloud.google.com/vertex-ai/generative-ai/docs)
- [Deploying Java apps to Cloud Run](https://cloud.google.com/run/docs/quickstarts/build-and-deploy/java)

---

**Author:** Viplav Fauzdar  
**Project:** Vertex AI Java POC — Spring Boot + Gemini  
**License:** Apache 2.0
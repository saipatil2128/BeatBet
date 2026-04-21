# 🎵 BeatBet — Music Hit Prediction API

> **Interview One-liner:** *"I trained a Linear Regression model on Spotify dataset using Weka in Java to predict song hit probability."*

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Weka](https://img.shields.io/badge/Weka-3.8.6-blue.svg)](https://www.cs.waikato.ac.nz/ml/weka/)
[![Maven](https://img.shields.io/badge/Maven-3.x-red.svg)](https://maven.apache.org/)

---

## 📖 Project Overview

**BeatBet** is a production-quality REST API that predicts whether a song will be a **HIT** or **FLOP** using Machine Learning. It trains a Linear Regression model on real Spotify audio feature data and exposes clean RESTful endpoints for training and prediction.

```
POST /api/train    →  Train the ML model on Spotify CSV data
POST /api/predict  →  Predict HIT or FLOP for a song
GET  /api/health   →  Check API and model status
```

---

## 🧱 Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.2.5 |
| Build Tool | Maven |
| ML Library | Weka 3.8.6 (Linear Regression) |
| JSON | Jackson (built-in with Spring) |
| CSV Parsing | OpenCSV 5.9 |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Boilerplate | Lombok |
| Testing | JUnit 5 + Mockito + AssertJ |

---

## 📂 Project Structure

```
beatbet/
├── src/
│   ├── main/
│   │   ├── java/com/beatbet/
│   │   │   ├── BeatBetApplication.java          # Spring Boot entry point
│   │   │   ├── controller/
│   │   │   │   └── PredictionController.java    # REST endpoints
│   │   │   ├── service/
│   │   │   │   ├── ModelTrainingService.java    # Training pipeline
│   │   │   │   └── PredictionService.java       # Prediction + HIT/FLOP logic
│   │   │   ├── ml/
│   │   │   │   └── WekaModelEngine.java         # Weka Linear Regression core
│   │   │   ├── model/
│   │   │   │   ├── SongFeatures.java            # Input DTO
│   │   │   │   ├── PredictionResult.java        # Output DTO
│   │   │   │   ├── TrainingResult.java          # Training metrics DTO
│   │   │   │   └── SpotifySongRecord.java       # Internal CSV record
│   │   │   ├── util/
│   │   │   │   ├── CsvDataLoader.java           # CSV parsing utility
│   │   │   │   └── DataNormalizer.java          # Min-Max normalization
│   │   │   ├── config/
│   │   │   │   ├── BeatBetProperties.java       # Typed config properties
│   │   │   │   └── SwaggerConfig.java           # OpenAPI documentation
│   │   │   └── exception/
│   │   │       ├── GlobalExceptionHandler.java  # Centralized error handling
│   │   │       ├── ModelNotTrainedException.java
│   │   │       └── DatasetLoadException.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── data/
│   │           └── spotify.csv                  # Training dataset
│   └── test/
│       └── java/com/beatbet/
│           ├── ModelTrainingServiceTest.java
│           ├── PredictionServiceTest.java
│           └── CsvDataLoaderTest.java
├── pom.xml
├── BeatBet_Postman_Collection.json
└── README.md
```

---

## 🤖 How Machine Learning Works (Simple Explanation)

### The Problem
Given a song's audio features, predict its **popularity score** (0–100), then classify it as **HIT** (≥ 60) or **FLOP** (< 60).

### The Algorithm: Linear Regression
Linear Regression finds the best-fit linear relationship between input features and the output:

```
popularity = w1×tempo + w2×energy + w3×danceability + w4×valence + bias
```

The model learns the weights (`w1, w2, w3, w4`) during training to minimize prediction error.

### The Pipeline

```
┌────────────────┐    ┌───────────────┐    ┌──────────────────┐
│  Spotify CSV   │───▶│  Normalize    │───▶│ Linear Regression│
│  (180+ songs)  │    │  Features     │    │  (Weka Weka)     │
└────────────────┘    └───────────────┘    └──────────────────┘
                                                    │
                              ┌─────────────────────┘
                              ▼
                    ┌──────────────────┐    ┌────────────────┐
                    │  Raw Score 0-100 │───▶│  ÷ 100 →       │
                    │  e.g. 73.4       │    │  0.734 → HIT   │
                    └──────────────────┘    └────────────────┘
```

### Features Explained
| Feature | What it means | Range |
|---------|--------------|-------|
| `tempo` | Speed of the song (BPM) | 0–300 |
| `energy` | Perceptual intensity and power | 0.0–1.0 |
| `danceability` | How suitable for dancing | 0.0–1.0 |
| `valence` | Musical positiveness (happy vs sad) | 0.0–1.0 |

### Why Normalization?
`tempo` ranges from 0–300, while `energy` ranges from 0–1. Without normalization, tempo would **dominate** the model just because of its larger scale. **Min-Max normalization** maps all features to [0.0, 1.0] so they contribute equally.

### Model Accuracy Metrics
- **Correlation Coefficient (R²)**: How well the model fits the data (closer to 1.0 = better)
- **MAE (Mean Absolute Error)**: Average prediction error in popularity points
- **RMSE (Root Mean Squared Error)**: Penalizes larger errors more heavily

---

## 🚀 How to Run the Project

### Prerequisites
- Java 17+
- Maven 3.6+
- IntelliJ IDEA or VS Code with Java Extension Pack

### Step 1: Clone / Open the Project
```bash
cd beatbet
```

### Step 2: Build the Project
```bash
mvn clean install -DskipTests
```

### Step 3: Run the Application
```bash
mvn spring-boot:run
```
Or run `BeatBetApplication.java` directly from your IDE.

The API will start at: **http://localhost:8080**

### Step 4: Train the Model
```bash
curl -X POST http://localhost:8080/api/train
```

### Step 5: Make Predictions
```bash
curl -X POST http://localhost:8080/api/predict \
  -H "Content-Type: application/json" \
  -d '{"tempo": 120, "energy": 0.8, "danceability": 0.75, "valence": 0.9}'
```

---

## 📡 API Endpoints

### `POST /api/train`
Train the ML model on the Spotify dataset.

**Response:**
```json
{
  "status": "Model trained and saved successfully",
  "instancesLoaded": 180,
  "correlationCoefficient": 0.8472,
  "meanAbsoluteError": 8.2341,
  "rootMeanSquaredError": 10.4521,
  "modelSavedAt": "models/model.model",
  "trainingTimeMs": 1250
}
```

---

### `POST /api/predict`
Predict whether a song will be a HIT or FLOP.

**Request Body:**
```json
{
  "tempo": 120,
  "energy": 0.8,
  "danceability": 0.75,
  "valence": 0.9
}
```

**Field Validation:**
| Field | Type | Required | Range |
|-------|------|----------|-------|
| tempo | Double | ✅ | 0–300 |
| energy | Double | ✅ | 0.0–1.0 |
| danceability | Double | ✅ | 0.0–1.0 |
| valence | Double | ✅ | 0.0–1.0 |

**Response:**
```json
{
  "hitProbability": 0.73,
  "prediction": "HIT",
  "rawScore": 73.0,
  "confidence": "HIGH"
}
```

**Prediction Logic:**
- `hitProbability >= 0.6` → **HIT**
- `hitProbability < 0.6` → **FLOP**

**Confidence Levels:**
| Confidence | Distance from threshold |
|-----------|------------------------|
| HIGH | ≥ 0.25 away |
| MEDIUM | 0.10–0.25 away |
| LOW | < 0.10 away (borderline) |

---

### `GET /api/health`
Check API health and model status.

**Response:**
```json
{
  "status": "UP",
  "service": "BeatBet Music Hit Prediction API",
  "version": "1.0.0",
  "modelReady": true,
  "timestamp": "2024-01-15T10:30:00"
}
```

---

## 🧪 Sample cURL Requests

```bash
# 1. Health check
curl http://localhost:8080/api/health

# 2. Train model
curl -X POST http://localhost:8080/api/train

# 3. Predict a HIT (high energy, danceable)
curl -X POST http://localhost:8080/api/predict \
  -H "Content-Type: application/json" \
  -d '{"tempo": 120, "energy": 0.8, "danceability": 0.75, "valence": 0.9}'

# 4. Predict a FLOP (low energy, not danceable)
curl -X POST http://localhost:8080/api/predict \
  -H "Content-Type: application/json" \
  -d '{"tempo": 60, "energy": 0.1, "danceability": 0.2, "valence": 0.1}'

# 5. Test validation error (energy > 1.0)
curl -X POST http://localhost:8080/api/predict \
  -H "Content-Type: application/json" \
  -d '{"tempo": 120, "energy": 1.5, "danceability": 0.7, "valence": 0.6}'

# 6. Open Swagger UI
open http://localhost:8080/swagger-ui.html
```

---

## 📊 Swagger UI

After starting the app, visit:
```
http://localhost:8080/swagger-ui.html
```

Full interactive API documentation with try-it-out functionality.

---

## 🧪 Running Tests

```bash
# Run all tests
mvn test

# Run with verbose output
mvn test -Dsurefire.useFile=false
```

---

## ⚙️ Configuration

Edit `src/main/resources/application.properties`:

```properties
# Change hit threshold (default: 0.6)
beatbet.hit.threshold=0.6

# Model file location
beatbet.model.path=models/model.model

# Dataset path (relative to classpath)
beatbet.dataset.path=data/spotify.csv
```

---

## 🎯 Key Design Decisions

1. **Weka LinearRegression** — Treats popularity prediction as a regression problem (0–100), then normalizes to probability. This is more expressive than binary classification.

2. **Min-Max Normalization** — Applied before training to prevent large-range features (tempo) from dominating small-range features (energy, danceability).

3. **Model Persistence** — The trained model is serialized to disk using `SerializationHelper`. On restart, it auto-loads so predictions work immediately without retraining.

4. **10-Fold Cross-Validation** — Used for evaluation to give an honest estimate of real-world accuracy on unseen data.

5. **Confidence Levels** — Goes beyond binary HIT/FLOP to provide actionable confidence (HIGH/MEDIUM/LOW) based on distance from the decision threshold.

---

## 📁 Adding Your Own Dataset

Replace `src/main/resources/data/spotify.csv` with your own CSV. Required columns:

```
track_name, artist_name, tempo, energy, danceability, valence, loudness, speechiness, popularity
```

Then retrain via `POST /api/train`.

---

## 🏗️ Architecture Diagram

```
HTTP Request
     │
     ▼
┌─────────────────────┐
│  PredictionController│  (REST Layer)
└──────────┬──────────┘
           │
     ┌─────┴──────┐
     ▼            ▼
┌──────────┐ ┌────────────────┐
│Prediction│ │ModelTraining   │  (Service Layer)
│Service   │ │Service         │
└────┬─────┘ └───────┬────────┘
     │               │
     ▼               ▼
┌─────────────────────────┐
│    WekaModelEngine       │  (ML Layer)
│  LinearRegression        │
└──────────┬──────────────┘
           │
     ┌─────┴──────┐
     ▼            ▼
┌──────────┐ ┌────────────┐
│CsvData   │ │DataNormal- │  (Util Layer)
│Loader    │ │izer        │
└──────────┘ └────────────┘
```

---

*Built with ❤️ for music and machine learning.*

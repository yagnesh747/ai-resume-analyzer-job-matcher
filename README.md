# AI Resume Analyzer and Job Matcher

An AI-powered career-support web application built with **Java 21, Spring Boot, Apache PDFBox, Apache POI, Apache OpenNLP, Bootstrap 5, and Chart.js**. It compares a candidate's resume against a target job description and generates an explainable matching report with supporting evidence and downloadable PDF output.

---

## 1. Project Overview

Candidates often struggle to see why their resumes align poorly with technical job descriptions—whether due to missing skill mentions, differing terminology, or unhighlighted project experience. **AI Resume Analyzer and Job Matcher** provides a transparent, privacy-first workflow where candidates can upload a PDF or DOCX resume (or paste resume text), review and edit extracted text and detected skills, compare against a job description, inspect matched evidence snippets, and export a formatted PDF report.

---

## 2. Problem Statement

Automated keyword filters and opaque scoring tools rarely explain *why* a resume matched or failed to match a role, and many online tools store sensitive personal resumes or send them to third-party APIs. There is a need for an explainable, local-first career-support tool that:
- Safely parses multi-format resumes in memory without persistent storage.
- Avoids false substring skill matches (e.g., matching `C` inside `CSS` or `Docker`).
- Explains every score with transparent formulas and direct resume evidence.

---

## 3. Project Objectives

1. **In-Memory Document Processing:** Validate and extract clean text from PDF and DOCX resumes safely up to 5 MB.
2. **Accurate Technical Skill Extraction:** Use a configurable skill dictionary with alias normalization and token-boundary safety.
3. **Hybrid Explainable Matching:** Combine rule-based technical skill matching (70%) with TF-IDF Cosine Similarity (30%).
4. **Human-in-the-Loop Review:** Allow candidates to correct extracted text and adjust detected skills prior to matching.
5. **Actionable Reporting:** Display interactive Chart.js visualizations, supporting evidence snippets, improvement suggestions, and downloadable PDF reports.

---

## 4. Features

- **Home Dashboard (`/`):** Introduction, 4-step workflow overview, and scoring breakdown.
- **Resume Upload & Manual Input (`/analyze`):**
  - Drag-and-drop `.pdf` and `.docx` upload (max 5 MB) with binary signature validation.
  - Clear detection of empty files, corrupted files, unsupported formats, password-protected PDFs, and scanned image-only PDFs.
  - Manual resume text input and one-click sample profile loaders (Java Developer, Python Developer, Full Stack Developer, AI/ML Engineer).
- **Extracted Text & Skill Review:** Editable extracted text box and interactive skill tags to remove false positives or add skills before scoring.
- **Results Dashboard (`/results`):**
  - Overall Combined Match Score, Skill Match Percentage, TF-IDF Similarity Percentage, and Total Unique Job Description Skills.
  - Clear separation of **Explicitly Matched Skills** (verifiable in resume text), **Manually Confirmed Skills** (user-added during review), **Inferred Skills** (kept separate and excluded from Explicit Skill Match %), and **Skills Not Detected in Supplied Resume Text**.
  - Interactive Chart.js Doughnut Gauge and Skill Comparison Bar Chart.
  - Supporting resume evidence snippets showing exact resume section and sentence for every explicit match.
  - Evidence-based improvement suggestions (e.g., SQL vs. MySQL distinction, Core Java + OOP strengths) that never advise fabricating skills.
  - One-click **Download PDF Report** with full scoring methodology, page numbering, and privacy disclaimer.
- **About & Privacy (`/about`):** Methodology, formulas, privacy policy, limitations, and project details.

---

## 5. Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.4.5, Spring Web, Spring Validation, Thymeleaf, Maven |
| **Frontend** | HTML5, CSS3, JavaScript (ES6+), Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4 |
| **Document Processing** | Apache PDFBox 3.0.3 (PDF extraction & PDF report generation), Apache POI 5.3.0 (DOCX extraction) |
| **AI/ML & NLP** | Apache OpenNLP 2.5.1, Custom Boundary-Safe Skill Dictionary, Java TF-IDF & Cosine Similarity |
| **Testing** | JUnit 5, Mockito, Spring Boot Test (`MockMvc`) |

---

## 6. Architecture

The application follows a clean layered architecture:

1. **Presentation Layer (`controller/`, `templates/`, `static/`):** Serves Thymeleaf UI pages and REST JSON/PDF endpoints.
2. **Service Layer (`service/`):** Orchestrates validation, extraction, matching, and PDF report generation in memory.
3. **Document Validation & Parsing Layer (`validation/`, `parser/`, `preprocessing/`):** Performs file signature checks, PDF/DOCX extraction, and technical-term-preserving text normalization.
4. **AI/ML & NLP Engine (`ml/`):** Configurable JSON skill dictionary, boundary-safe skill extractor, OpenNLP keyword extractor, TF-IDF vectorizer, cosine similarity calculator, and explainable suggestion generator.

---

## 7. Folder Structure

```text
ai-resume-analyzer/
├── src/
│   ├── main/
│   │   ├── java/com/resumeanalyzer/
│   │   │   ├── ResumeAnalyzerApplication.java
│   │   │   ├── config/
│   │   │   │   └── WebConfig.java
│   │   │   ├── controller/
│   │   │   │   ├── PageController.java
│   │   │   │   ├── ResumeController.java
│   │   │   │   ├── JobController.java
│   │   │   │   ├── MatchingController.java
│   │   │   │   ├── ReportController.java
│   │   │   │   └── SampleDataController.java
│   │   │   ├── dto/
│   │   │   │   ├── ApiErrorResponse.java
│   │   │   │   ├── InferredSkillEvidence.java
│   │   │   │   ├── JobValidationRequest.java
│   │   │   │   ├── JobValidationResponse.java
│   │   │   │   ├── MatchedSkillEvidence.java
│   │   │   │   ├── MatchingRequest.java
│   │   │   │   ├── MatchingResponse.java
│   │   │   │   ├── ReportRequest.java
│   │   │   │   ├── ResumeTextRequest.java
│   │   │   │   └── ResumeUploadResponse.java
│   │   │   ├── exception/
│   │   │   │   ├── FileParsingException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── InvalidFileException.java
│   │   │   │   └── ValidationException.java
│   │   │   ├── ml/
│   │   │   │   ├── CosineSimilarity.java
│   │   │   │   ├── KeywordExtractor.java
│   │   │   │   ├── MatchingEngine.java
│   │   │   │   ├── SkillDictionary.java
│   │   │   │   ├── SkillExtractor.java
│   │   │   │   ├── SkillMatcher.java
│   │   │   │   └── TfIdfMatcher.java
│   │   │   ├── parser/
│   │   │   │   ├── DocxParser.java
│   │   │   │   └── PdfParser.java
│   │   │   ├── preprocessing/
│   │   │   │   └── TextPreprocessor.java
│   │   │   ├── service/
│   │   │   │   ├── JobService.java
│   │   │   │   ├── MatchingService.java
│   │   │   │   ├── ReportService.java
│   │   │   │   └── ResumeService.java
│   │   │   └── validation/
│   │   │       └── FileValidator.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── skills-dictionary.json
│   │       ├── static/
│   │       │   ├── css/styles.css
│   │       │   ├── images/logo.svg
│   │       │   └── js/
│   │       │       ├── analyze.js
│   │       │       ├── app.js
│   │       │       └── results.js
│   │       └── templates/
│   │           ├── fragments/layout.html
│   │           ├── about.html
│   │           ├── analyze.html
│   │           ├── index.html
│   │           └── results.html
│   └── test/java/com/resumeanalyzer/
│       ├── controller/IntegrationWorkflowTest.java
│       ├── ml/MatchingEngineTest.java
│       ├── parser/ResumeParsingAndValidationTest.java
│       └── service/MatchingServiceMockitoTest.java
├── sample-data/
│   ├── aiml-engineer-jd.txt
│   ├── aiml-engineer-resume.txt
│   ├── fullstack-developer-jd.txt
│   ├── fullstack-developer-resume.txt
│   ├── java-developer-jd.txt
│   ├── java-developer-resume.txt
│   ├── python-developer-jd.txt
│   └── python-developer-resume.txt
├── reports/
├── pom.xml
├── README.md
└── .gitignore
```

---

## 8. Requirements & Installation Instructions

### Prerequisites
1. **Java Development Kit (JDK) 21 or higher**
   - Verify installation:
     ```bash
     java -version
     ```
   - Install Eclipse Temurin JDK 21+ from [adoptium.net](https://adoptium.net/) if not installed.
2. **Apache Maven 3.9+**
   - Verify installation:
     ```bash
     mvn -version
     ```
   - Or use the Maven installation bundled with IntelliJ IDEA.

### Key Maven Dependencies (`pom.xml`)
- `org.springframework.boot:spring-boot-starter-web`
- `org.springframework.boot:spring-boot-starter-thymeleaf`
- `org.springframework.boot:spring-boot-starter-validation`
- `org.springframework.boot:spring-boot-starter-data-jpa`
- `com.h2database:h2` (runtime embedded SQL store for anonymized score history)
- `org.apache.pdfbox:pdfbox:3.0.3`
- `org.apache.poi:poi-ooxml:5.3.0`
- `org.apache.opennlp:opennlp-tools:2.5.1`
- `org.springframework.boot:spring-boot-starter-test` (test scope)

---

## 9. How to Run the Application

1. Clone or open the project directory.
2. Build and run the Spring Boot application:
   ```bash
   mvn spring-boot:run
   ```
   *(If Maven is not on your system `PATH`, run using IntelliJ IDEA's bundled Maven or `mvn.cmd` path.)*
3. Open your browser and navigate to:
   ```text
   http://localhost:8080
   ```

### Cloud Deployment (Vercel Frontend + Spring Boot Backend)
Vercel hosts static frontends and Node/serverless runtimes, not persistent Spring Boot JVM processes. This project supports **both** monolithic local/Docker deployment and split cloud deployment:
1. **Deploy the Spring Boot Backend (Render / Railway / Fly.io / Koyeb)** using the included `Dockerfile`:
   - Set `PORT=8080` (or platform-injected `PORT`) and `CORS_ALLOWED_ORIGINS=https://ai-resume-analyzer-job-matcher-hlnj.vercel.app,http://localhost:8080`.
2. **Deploy the Static Frontend on Vercel** using `vercel.json` + `scripts/build-vercel.mjs`:
   - Build Command: `node scripts/build-vercel.mjs` (or `npm run build`)
   - Output Directory: `dist`
   - Environment Variable: `BACKEND_API_URL=https://your-deployed-backend-url`
   - Clean URLs (`/`, `/analyze`, `/results`, `/history`, `/about`) are handled automatically via `vercel.json`.

---

## 10. API Documentation

### 1. Upload Resume (`POST /api/resume/upload`)
- **Content-Type:** `multipart/form-data` (form field `file`)
- **Description:** Validates `.pdf`/`.docx` file (<= 5 MB), extracts text in memory, preprocesses text, and detects technical skills & keywords.

### 2. Analyze Manual Resume Text (`POST /api/resume/analyze-text`)
- **Content-Type:** `application/json`
- **Body:** `{ "text": "..." }`
- **Description:** Cleans manually pasted or edited resume text and extracts skills and keywords.

### 3. Validate Job Description (`POST /api/job/validate`)
- **Content-Type:** `application/json`
- **Body:** `{ "jobTitle": "Java Backend Developer", "jobDescription": "..." }`
- **Description:** Validates non-empty inputs, cleans text, and returns identified job skills and keywords.

### 4. Run Matching Analysis (`POST /api/matching/analyze`)
- **Content-Type:** `application/json`
- **Body:**
  ```json
  {
    "jobTitle": "Java Backend Developer",
    "jobDescription": "We need Java, Spring Boot, REST APIs, PostgreSQL, and Docker.",
    "resumeText": "Built microservices with Java, Spring Boot, and PostgreSQL.",
    "customResumeSkills": ["Java", "Spring Boot", "PostgreSQL"],
    "customJobSkills": null
  }
  ```
- **Response Highlights:** Returns `combinedScore`, `skillMatchScore`, `textSimilarityScore`, `totalJobSkills`, `matchedSkillCount`, `inferredSkillCount`, `matchedSkills`, `explicitlyMatchedSkills`, `manuallyConfirmedSkills`, `matchedSkillsWithEvidence`, `inferredSkills`, `skillsNotDetected`, `resumeKeywords`, `jobKeywords`, `improvementSuggestions`, `disclaimer`, and an HMAC-SHA256 `reportSignature`.

### 5. Download PDF Report (`POST /api/report/download`)
- **Content-Type:** `application/json` (accepts the signed `MatchingResponse` JSON payload)
- **Integrity Check:** Verifies the server-issued `reportSignature` so client-side tampering with scores or skills is rejected (`400 Bad Request`).
- **Response:** `application/pdf` binary attachment with multi-page layout and `Page X of Y` footers.

### 6. Load Sample Profile (`GET /api/samples/{role}`)
- **Roles:** `java`, `python`, `fullstack`, `aiml`
- **Description:** Returns synthetic resume and job description pairs from `sample-data/` for demonstration.

### 7. Inspect Skill Dictionary (`GET /api/matching/skills-dictionary`)
- **Description:** Lists all configured skill categories and canonical skill names from `skills-dictionary.json`.

### 8. Analysis History API (`GET /api/history`, `DELETE /api/history/{id}`, `DELETE /api/history`)
- **Description:** Lists recent persisted match summaries from the H2/JPA store (top 20 newest-first) and supports deleting individual runs or clearing history.
- **Privacy Guarantee:** Persists only role title, timestamp, scores, and skill summaries—never raw resume text, filenames, or evidence quotes. Also exposed in the UI at `/history`.

---

## 11. Matching Algorithm & Score Calculation

### Step 1: Skill Extraction
- Reads configurable categories and aliases from `src/main/resources/skills-dictionary.json` (including canonical `Java` unifying `Core Java`/`Java SE`, OOP, DSA, Collections Framework, Multithreading, Spring Framework, Spring Boot, Spring Data JPA, Spring Security, Microservices, REST APIs, JDBC, Hibernate, SQL, MySQL, HTML, CSS, JavaScript, Git, GitHub, Maven, Gradle, JUnit, Problem-solving, Debugging, Python/ML/Computer Vision, Docker, Kubernetes, CI/CD, AWS, and Linux).
- Applies token-boundary regex matching so `C` does not falsely match inside `CSS`, `C++`, `C#`, `Docker`, or `React`, `SQL` does not falsely match inside `MySQL` or `PostgreSQL`, `Core Java` normalizes to canonical `Java` (counted once, not twice), and `Spring Boot` or seasonal strings like `"Spring 2024"` / `"Spring Hackathon"` do not falsely trigger `Spring Framework`.

### Step 2: Skill Match Score (70% Weight)
$$\text{Skill Match Score} = \left( \frac{\text{Unique Confirmed/Explicitly Matched JD Skills}}{\text{Total Unique Job Description Skills}} \right) \times 100$$
*(Inferred skills are reported in their own separate category and are excluded from the Skill Match Score.)*

### Step 3: TF-IDF & Cosine Similarity (30% Weight)
- Normalizes technical synonyms (`OOP`, `DSA`, `RESTful Services`, `Core Java`, `Spring Boot`, `JS`, etc.), removes English stop words and generic HR boilerplate, applies Apache OpenNLP `PorterStemmer` to general contextual terms, and preserves technical tokens (`C++`, `C#`, `.NET`, `Node.js`, `Scikit-learn`).
- Computes sublinear term frequency ($1 + \ln(\text{tf})$) with smooth IDF: $\text{idf}(t) = \ln\left(\frac{1 + N}{1 + \text{df}(t)}\right) + 1$ across the two-document pair.
- Computes cosine similarity between the resume and job description TF-IDF vectors.

### Step 4: Combined Score
$$\text{Combined Score} = (\text{Skill Match Score} \times 0.70) + (\text{TF-IDF Similarity} \times 0.30)$$

> **Important:** This score is a text and skill similarity indicator only—it is **not** a hiring probability or prediction of interview selection.

---

## 12. Screenshots & Demo Walkthrough

*(Note: No static screenshot images are committed in this repository; run the application locally at `http://localhost:8080` to preview the Home Page, Resume Checker 3-step workflow, Chart.js Results Dashboard, and About page.)*

1. Open `https://ai-resume-analyzer-job-matcher-hlnj.vercel.app/` (**Home** page) and upload a PDF or DOCX resume (or click **Open Resume Checker** -> `/analyze`).
2. Review the extracted resume text and detected skills in Step 2; optionally add or remove skills (manually added skills are tracked separately as **Manually Confirmed Skills**).
3. Enter your exact target Job Title and Job Description in Step 3, optionally preview JD skills, and click **Analyze Resume**.
4. Inspect the **Results Dashboard** (`/results`) with Overall Match %, Skill Match %, TF-IDF Similarity %, Explicitly Matched / Manually Confirmed / Inferred / Not Detected categories, Supporting Evidence, Keywords, and Suggestions.
5. Click **Download PDF Report** to export a paginated, multi-section PDF summary.

Synthetic sample resumes and job descriptions for four roles are provided in `sample-data/`:
- `java-developer-resume.txt` / `java-developer-jd.txt`
- `python-developer-resume.txt` / `python-developer-jd.txt`
- `fullstack-developer-resume.txt` / `fullstack-developer-jd.txt`
- `aiml-engineer-resume.txt` / `aiml-engineer-jd.txt`

**Example Verified Output Structure (Resume with Java, SQL, JavaScript, HTML, CSS, OOP, DSA, Git, GitHub, Debugging vs. 18-skill Java Developer JD):**
- **Total Unique JD Skills:** `18` (`Java` and `Core Java` canonicalized as one skill)
- **Explicitly Matched Skills:** `10` (`55.56%`)
- **Manually Confirmed Skills:** `0`
- **Inferred Skills:** `0`
- **Not Detected in Supplied Resume Text:** `Problem-solving`, `Spring Boot`, `REST APIs`, `JDBC`, `Hibernate`, `MySQL`, `Maven`, `JUnit`
- **Evidence Snippet:** `[Technical Skills | EXPLICIT] Languages: Java, SQL, JavaScript, HTML, CSS`

---

## 13. Privacy Policy & Limitations

### Privacy Considerations
- Uploaded resume files are read into memory (`byte[]`) and discarded after the HTTP request finishes.
- Only anonymized match metrics (job title, score percentages, skill summaries) are persisted via Spring Data JPA/H2; raw resume text, filenames, and quoted evidence snippets are never stored in the database.
- Resume text is never logged or transmitted to external third-party AI APIs.

### Limitations
- Scanned image-only PDFs without embedded text cannot be extracted without external OCR and will prompt the user to paste text manually.
- Dictionary matching relies on configured skills/aliases (though users can edit detected skills in the review step).
- Similarity scores measure textual alignment only and cannot evaluate real-world engineering depth, soft skills, or hiring outcomes.

---

## 14. Testing Instructions

Run the full automated JUnit 5, Mockito, and Spring MockMvc test suite:
```bash
mvn test
```

---

## 15. Future Enhancements

- Optional local OCR integration (e.g., Tesseract) for scanned image-only PDFs while keeping zero-storage processing.
- User-customizable skill dictionaries editable through an admin/settings view.
- Side-by-side comparison mode across multiple target job descriptions for the same uploaded resume.

---



# IRIS ZONE
### Secure Civic Grievance Management & Tracking Platform

<p align="center">
  <strong>AI-Powered Civic Complaint Verification, Ward-Based Routing and Tracking</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-orange?logo=openjdk" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen?logo=springboot" alt="Spring Boot">
  <img src="https://img.shields.io/badge/MySQL-Database-blue?logo=mysql" alt="MySQL">
  <img src="https://img.shields.io/badge/AI-Google%20Gemini-blueviolet" alt="Google Gemini">
  <img src="https://img.shields.io/badge/Frontend-HTML%20%7C%20CSS%20%7C%20JS-orange" alt="Frontend">
  <img src="https://img.shields.io/badge/Maps-OpenStreetMap-green" alt="OpenStreetMap">
</p>

---

## 📌 Overview

**IRIS ZONE (Integrated Reporting & Infrastructure System)** is an AI-powered civic grievance management and tracking platform designed to improve the way citizens report public infrastructure problems and how municipal authorities manage and resolve them.

Traditional complaint management systems often involve manual reporting, limited transparency, delayed communication and difficulties in identifying the appropriate authorities.

IRIS ZONE addresses these challenges by combining **Artificial Intelligence, geolocation, automated ward-based routing and centralized complaint tracking** into a unified web application.

Citizens can submit civic complaints using camera-based reporting or image uploads. The system uses Google Gemini AI to analyze submitted images and assist in identifying the complaint category, severity and description.

Based on the reporting method, location information is used to route complaints towards the appropriate ward. Administrators and ward councillors can manage complaints, update their status and record resolution evidence.

## 🎯 Objectives

- Simplify civic complaint registration and management.
- Use AI-assisted image analysis for complaint verification.
- Reduce manual effort in complaint categorization.
- Route complaints according to geographical ward information.
- Provide transparent complaint tracking.
- Enable ward councillors to manage and update complaints.
- Maintain complaint history for accountability.

## 🖥️ Application Screenshots

> Replace the image paths below with screenshots captured from the actual running application.

Create a folder named `Snapshots` in the project root and add your screenshots.

### 1. Home Page

![IRIS ZONE Home Page](iris_zone/uploads/Snapshots/home.png)

### 2. Complaint Submission

![Complaint Submission](iris_zone/uploads/Snapshots/complaint_page.png)

### 3. Admin Dashboard

![Admin Dashboard](iris_zone/uploads/Snapshots/admin_dashboard.png)

### 4. Ward Councillor Dashboard

![Councillor Dashboard](iris_zone/uploads/Snapshots/councillor_dashboard.png)

### 5. Complaint Tracking

![Complaint Tracking](iris_zone/uploads/Snapshots/complaint_tracking_page.png)

### 6. Complaint Resolution

![Complaint Resolution](iris_zone/uploads/Snapshots/ai_based_complaint_verification.png)

---

## ✨ Key Features

### 1. Multiple Complaint Submission Methods

- Camera-based complaint submission.
- Image upload-based complaint submission.
- Location capture through browser geolocation for camera-based complaints.
- Ward selection for image-upload complaints.

### 2. AI-Powered Complaint Analysis

Integrated with Google's Gemini AI to analyze submitted complaint images.

The AI assists with:

- Image relevance checking.
- Complaint category identification.
- Severity assessment.
- Complaint description generation.

This helps reduce manual classification and supports more structured complaint registration.

### 3. Geolocation-Based Ward Routing

- Captures geographical coordinates through browser GPS for camera-based submissions.
- Uses the Haversine distance formula to identify the nearest configured ward reference point.
- Uses the citizen-selected ward for image-upload submissions.
- Associates complaints with the corresponding ward workflow.

### 4. Complaint Tracking

Citizens can track submitted complaints using:

- Unique Complaint ID.
- Registered 10-digit phone number.

Complaint status and available updates can be viewed through the tracking interface.

### 5. Admin Management

Administrators can:

- Manage complaint records.
- Manage ward information.
- Configure ward reference coordinates.
- View complaint information.
- Access complaint-related records.
- Monitor feedback.

### 6. Ward Councillor Management

Ward councillors can:

- View complaints assigned to their ward.
- Access complaint details.
- Update complaint status.
- Submit resolution remarks.
- Upload resolution photographs.

### 7. Complaint Status History

The system maintains complaint status history to support tracking and provide a record of status changes.

### 8. Citizen Feedback

Citizens can submit star-based feedback regarding the complaint resolution experience.

---

## 🏗️ System Architecture

IRIS ZONE follows a server-side web application architecture using Spring Boot, Thymeleaf and MySQL.

```mermaid
flowchart TD
    A[Citizen / Administrator / Councillor]
    B[Web Browser]
    C[HTML CSS JavaScript]
    D[Spring Boot Application]
    E[Spring Security]
    F[Complaint Management]
    G[Google Gemini AI]
    H[Geolocation and Ward Routing]
    I[Spring Data JPA]
    J[(MySQL Database)]
    K[Evidence Image Storage]
    L[OpenStreetMap Links]

    A --> B
    B --> C
    C --> D
    D --> E
    E --> F
    F --> G
    F --> H
    F --> I
    I --> J
    F --> K
    H --> L
```

### Architecture Explanation

1. **Presentation Layer:** Thymeleaf templates, HTML, CSS and JavaScript provide the user interface.
2. **Application Layer:** Spring Boot handles application logic and complaint processing.
3. **Security Layer:** Spring Security manages authentication and authorization.
4. **AI Integration:** Gemini analyzes complaint images and provides classification assistance.
5. **Geolocation Module:** Processes location information and identifies the nearest configured ward reference point.
6. **Persistence Layer:** Spring Data JPA communicates with MySQL.
7. **Evidence Storage:** Complaint and resolution images are stored using the application's configured file storage mechanism.

---

## 🔄 Application Workflow

```mermaid
flowchart TD
    A([Start])
    B[Open IRIS ZONE]
    C[Choose Complaint Submission Method]
    D[Camera Submission]
    E[Image Upload]
    F[Capture GPS Coordinates]
    G[Select Ward]
    H[AI Image Analysis]
    I{Image Accepted?}
    J[Identify Nearest Ward]
    K[Use Selected Ward]
    L[Register Complaint]
    M[Generate Complaint ID]
    N[Complaint Assigned to Ward]
    O[Councillor Reviews Complaint]
    P[Update Status and Upload Resolution Evidence]
    Q[Citizen Tracks Complaint]
    R([End])

    A --> B --> C
    C --> D
    C --> E
    D --> F
    E --> G
    F --> H
    G --> H
    H --> I
    I -- No --> C
    I -- Yes --> J
    I -- Yes --> K
    J --> L
    K --> L
    L --> M --> N --> O --> P --> Q --> R
```

---

## 🛠️ Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java |
| Backend Framework | Spring Boot |
| Frontend | HTML, CSS, JavaScript |
| Template Engine | Thymeleaf |
| Database | MySQL |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Password Encryption | BCrypt |
| AI Integration | Google Gemini API |
| Location Services | Browser Geolocation |
| Map Reference | OpenStreetMap |
| Data Processing | Apache Commons CSV |
| Build Tool | Apache Maven |
| Version Control | Git and GitHub |

---

## 📂 Project Structure

The following is a logical overview. Refer to the actual repository for the exact package and directory names.

```text
iris_zone/
├── .github/
├── .vscode/
├── logs/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/iriszone/          # controller, service, repository, entity, config
│   │   └── resources/
│   │       ├── static/               # css, js, images
│   │       ├── templates/
│   │       ├── application*.properties
│   │       ├── messages.properties
│   │       └── messages_kn.properties
│   └── test/
├── target/
├── uploads/
│   ├── complaints/
│   ├── resolutions/
│   ├── Snapshots/
│   └── .gitkeep
├── .gitignore
├── pom.xml
└── README.md

---

## ⚙️ Installation and Setup

Follow these instructions to run IRIS ZONE locally.

### Prerequisites

Install the following:

- Java JDK 17 or compatible configured project JDK.
- Apache Maven.
- MySQL Server.
- IntelliJ IDEA / Eclipse / VS Code.
- Google Gemini API key.

### Step 1: Clone the Repository

```bash
git clone https://github.com/YOUR-USERNAME/YOUR-REPOSITORY.git
```

Navigate into the project:

```bash
cd IRIS-ZONE
```

### Step 2: Configure MySQL

Create a database:

```sql
CREATE DATABASE iris_zone;
```

Configure your database connection in `application.properties`.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/iris_zone
spring.datasource.username=YOUR_DB_USERNAME
spring.datasource.password=YOUR_DB_PASSWORD

spring.jpa.hibernate.ddl-auto=update
```

Update the configuration according to your local MySQL installation.

### Step 3: Configure Gemini API

Generate an API key through Google AI Studio.

Configure the Gemini API credentials using the application's expected configuration properties.

**Never upload API keys, database passwords or other secrets to GitHub.**

### Step 4: Build the Application

Run:

```bash
mvn clean install
```

### Step 5: Run the Application

```bash
mvn spring-boot:run
```

Alternatively, execute the generated JAR:

```bash
java -jar target/your-application.jar
```

### Step 6: Open the Application

Open your browser and navigate to:

```text
http://localhost:8080
```

The application should now be accessible locally.

---

## 🔐 Security Considerations

IRIS ZONE incorporates security mechanisms to protect application access and user credentials.

- Spring Security for authentication and authorization.
- BCrypt password hashing.
- Session-based authentication.
- Access control for administrative and councillor workflows.
- Login attempt restrictions.
- Server-side complaint management.

**Security Best Practices**

- Keep API credentials outside public repositories.
- Use HTTPS in production.
- Restrict access to uploaded evidence.
- Use strong database credentials.
- Validate uploaded files and user inputs.
- Review privacy requirements before exposing phone-based complaint tracking publicly.

---

## 📍 Location and Mapping

IRIS ZONE uses geographical information to support ward-based complaint routing.

For camera-based submissions:

1. The browser requests location permission.
2. GPS coordinates are captured.
3. The application compares the coordinates with configured ward reference points.
4. The nearest reference point is identified using the Haversine distance formula.
5. The complaint is associated with the identified ward.

For image-upload submissions, the citizen selects the ward.

OpenStreetMap is used to provide map-related links.

> Note: The current implementation uses ward reference points rather than complete geographical ward boundaries. Nearest-point matching does not independently guarantee that a location lies within an official ward boundary.

---

## ⚠️ Current Limitations

IRIS ZONE is an evolving project. The following limitations should be considered:

- AI-based image analysis is not a guarantee of complaint authenticity.
- AI classification depends on the quality and availability of the external AI service.
- Ward routing uses configured reference coordinates rather than polygon-based boundary verification.
- Camera GPS coordinates are not independently verified.
- Image-upload complaints rely on citizen-selected ward information.
- OpenStreetMap integration provides map references rather than a complete navigation or routing engine.
- Production-grade notification and automated escalation features are not currently implemented.

---

## 🚀 Future Enhancements

Potential improvements include:

- Integration of official ward boundary polygons.
- Advanced geospatial routing.
- Automated email and SMS notifications.
- Automatic escalation of unresolved complaints.
- Duplicate complaint detection.
- Advanced complaint analytics and reporting.
- Interactive ward map for administrators.
- Improved evidence storage using cloud object storage.
- Mobile application integration.
- Enhanced AI-based complaint classification.

---

## 👨‍💻 Contributors

Developed as a collaborative academic project at **Bangalore Technological Institute**.

| Name | USN |
|---|---|
| Basavaraj Holimath | 1BH23CS010 |
| Chidananda P | 1BH23CS013 |
| G N Shanthaveeragowda | 1BH23CS019 |
| Manoj Somayya Mathad | 1BH23CS047 |

---

## 🎓 Academic Project

**Institution:** Bangalore Technological Institute

**Project:** IRIS ZONE – Secure Civic Grievance Management & Tracking Platform

**Domain:** Artificial Intelligence, Web Development and Smart Governance

---

## 🤝 Contributing

Contributions, suggestions and improvements are welcome.

If you would like to contribute:

1. Fork this repository.
2. Create a new feature branch.
3. Commit your changes.
4. Push the branch.
5. Open a Pull Request.

---

## 📄 License

No open-source license has currently been assigned to this repository.

Unless a license is added, all rights remain with the copyright holders. Do not assume that the code is available for unrestricted reuse or redistribution.

---

<p align="center">
  <strong>IRIS ZONE</strong>
  <br>
  Building a More Responsive and Accountable Civic Grievance System.
  <br><br>
  <sub>Developed with Java, Spring Boot, MySQL and AI Integration.</sub>
</p>

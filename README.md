# UNIVERSITY ETHICS, MISCONDUCT AND SAFEGUARDING REPORTING SYSTEM (UEMSSRS)

## Project Overview

The University Ethics, Misconduct and Safeguarding Reporting System (UEMSSRS) is a web-based application designed to help universities manage, track, and respond to ethical misconduct and safeguarding reports.

The system aims to provide a centralized platform for submitting reports, managing cases, conducting investigations, recording decisions, and maintaining accountability throughout the reporting and case management process.

## Project Objectives

- Provide a centralized reporting platform.
- Improve the management and tracking of reported cases.
- Support structured investigation and decision-making processes.
- Maintain secure records of reports and case activities.
- Improve transparency and accountability.
- Protect sensitive reporting information.

## Technologies Used

### Backend
- Java
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- Maven

### Database
- PostgreSQL

### Frontend
- HTML
- CSS
- JavaScript
- React / Vite (frontend development)

### Development Tools
- IntelliJ IDEA
- PostgreSQL / pgAdmin
- Postman
- Git and GitHub

## Main System Modules

- User Authentication and Authorization
- Report Management
- Safeguarding Case Management
- Case Assignment
- Investigation Management
- Evidence Management
- Decision Management
- Notification Management
- Audit and Activity Tracking

## User Roles

The system supports the following roles:

1. REPORTER
2. INTAKE_OFFICER
3. CASE_MANAGER
4. INVESTIGATOR
5. DECISION_AUTHORITY
6. SYSTEM_ADMINISTRATOR
7. AUDITOR

## Database

The application uses PostgreSQL as its relational database management system.

Database name: `uemssrs_db`

## Project Status

**Work in Progress**

The system is under active development. Backend implementation, database integration, security, and frontend development are being developed and tested.

## Installation and Setup

### Prerequisites

- Java Development Kit (JDK)
- PostgreSQL
- IntelliJ IDEA or another Java IDE
- Git

### Clone the Repository

```bash
git clone https://github.com/yordanosajebe/UEMSSRS.git
```

### Configure the Database

Create a PostgreSQL database named:

```sql
CREATE DATABASE uemssrs_db;
```

Configure your database connection and provide your database password through the `DB_PASSWORD` environment variable.

### Run the Application

On Windows, open the project directory in a terminal and execute:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend application runs on:

```text
http://localhost:8080
```

## Repository

GitHub: https://github.com/yordanosajebe/UEMSSRS

## Developer

**Yordanos Ajebe**

Computer Engineering Student  
Bahir Dar University

---

*This project is developed as an academic software engineering project.*

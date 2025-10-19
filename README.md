# Kaiburr Task 1 – Java Backend & REST API
Siddharth A Shetty
Kaiburr Internship Assessment – 2025

## 📌 Objective
Implement a Java Spring Boot REST API for managing and executing “Task” objects stored in MongoDB.

Each task includes:
- `id`, `name`, `owner`, `command`
- `taskExecutions`: start time, end time, and output.

---

## ⚙️ Endpoints Implemented

|  Method  |       Endpoint        |        Description       |
|--------  |-----------------------|--------------------------|
|  `GET`   |     `/tasks`          | Get all tasks            |
|  `GET`   |     `/tasks/{id}`     | Get tasks by ID          |
|  `PUT`   |     `/tasks`          | Create or update a task  |
| `DELETE` |     `/tasks/{id}`     | Delete a task by ID      |
|  `GET`   | `/tasks/search?name=` | Search tasks by name     |
|  `PUT`   | `/tasks/{id}/execute` | Execute the task command |

---

## 🧠 Command Validation
Commands are validated to prevent unsafe shell operations (e.g., `rm`, `shutdown`, etc.).

---

## 🧰 Tech Stack
- Java 21  
- Spring Boot  
- MongoDB  
- Maven  

---

## Start MongoDB Container
```bash
docker run -d --name mongo -p 27017:27017 -v mongo-data:/data/db mongo:6.0

---

## 🚀 How to Run
```bash
cd backend
mvn spring-boot:run

## Build docker image
```bash
cd backend
docker build -t kaiburr-task-app:1.0 .

## 🚀 Steps to Deploy
```bash
kubectl apply -f k8s/mongo-pv-pvc.yaml
kubectl apply -f k8s/mongo-deployment.yaml
kubectl apply -f k8s/app-deployment.yaml

## Verification 
curl -X GET http://localhost:8080/tasks





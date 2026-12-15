# Build: docker build -t chessena-backend server/backend
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
# Cấu hình qua biến môi trường: DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, INTERNAL_API_KEY, PORT
EXPOSE 8080
# Gói miễn phí chỉ có 512 MB RAM: giới hạn heap và số luồng để không bị tràn bộ nhớ
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

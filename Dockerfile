# 1. Aşama: Derleme (Build)
FROM maven:3.9.6-eclipse-temurin-21 AS build
COPY . .
RUN mvn clean package -DskipTests

# 2. Aşama: Çalıştırma (Runtime) - JDK yerine daha hafif olan JRE kullanılıyor
FROM eclipse-temurin:21-jre
COPY --from=build /target/lightlife-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
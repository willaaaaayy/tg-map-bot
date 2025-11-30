FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app

# Установка Maven
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*

# Копируем pom.xml сначала для кеширования зависимостей
COPY pom.xml .
# Загружаем зависимости (этот слой будет кешироваться, если pom.xml не изменился)
RUN mvn dependency:go-offline -B

# Копируем исходный код и собираем
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/tg-map-bot-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]


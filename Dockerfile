# Etapa 1: Compilación del binario ejecutable con Maven
FROM maven:3.9.6-eclipse-temurin-17-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Etapa 2: Imagen de ejecución liviana basada en JRE 17
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Exposición explícita del puerto de la aplicación
EXPOSE 8081

# Límite de memoria JVM ajustado para el plan gratuito de 512 MB RAM
ENTRYPOINT ["java", "-Xmx384m", "-jar", "app.jar"]

FROM eclipse-temurin:24-jdk AS builder
WORKDIR /app

COPY src/main/java ./src/main/java
RUN mkdir -p build/classes \
    && find src/main/java -name "*.java" > build/classes/sources.txt \
    && javac -encoding UTF-8 -d build/classes @build/classes/sources.txt

FROM eclipse-temurin:24-jre
WORKDIR /app

COPY --from=builder /app/build/classes ./build/classes
COPY web ./web

ENV PORT=3000
EXPOSE 3000

CMD ["java", "-cp", "build/classes", "com.medibridge.MediBridgeApp", "--server"]

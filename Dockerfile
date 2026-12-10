FROM maven:3.9.12-eclipse-temurin-21 AS build
WORKDIR /work
COPY pom.xml .
COPY src/ src/
RUN mvn -B -ntp clean verify && \
    mvn -B -ntp dependency:copy -Dartifact=org.postgresql:postgresql:42.7.8 \
      -DoutputDirectory=/driver -Dmdep.stripVersion=true

FROM quay.io/wildfly/wildfly:39.0.1.Final-2-jdk21
COPY --chown=jboss:root --from=build /driver/postgresql.jar /tmp/postgresql.jar
COPY --chown=jboss:root deploy/datasource.cli /tmp/datasource.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh \
    --commands='embed-server --std-out=echo --server-config=standalone.xml,deploy /tmp/postgresql.jar,run-batch --file=/tmp/datasource.cli,stop-embedded-server'
COPY --chown=jboss:root --from=build /work/target/point-check.war \
    /opt/jboss/wildfly/standalone/deployments/
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
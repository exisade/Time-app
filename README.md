# Time App

Java web application that displays the current time with timezone support.

## Features

* Current time display
* `timezone` query parameter support
* Timezone validation using a servlet filter
* Cookie support (`lastTimezone`)
* HTML rendering with Thymeleaf

## Technologies

* Java 17
* Maven
* Apache Tomcat 10.1
* Jakarta Servlet API
* Thymeleaf

## Run

```bash
mvn clean package
```

Deploy the generated `.war` file from the `target` directory to the Tomcat `webapps` folder.

Open:

```text
http://localhost:8080/time-app/time
```

@echo off
set JAVA_HOME=C:\PROGRA~1\ECLIPS~1\JDK-21~1.10-
set PATH=%JAVA_HOME%\bin;%PATH%
"C:\Users\WAHAJ\AppData\Local\Programs\IntelliJ IDEA 2025.3.2\plugins\maven\lib\maven3\bin\mvn.cmd" package -DskipTests 2>&1
pause

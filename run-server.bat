@echo off
javac -cp ".;sqlite-jdbc.jar" *.java
java -cp ".;sqlite-jdbc.jar" BookingServer
pause

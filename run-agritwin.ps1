$ErrorActionPreference = "Stop"

# Builds first, then launches JavaFX with the SQLite driver on the classpath.
$javaFxLib = "C:\JAVAFX\javafx-sdk-25.0.2\lib"
$sqliteJar = "sqlite-jdbc-3.42.0.0.jar"

& "$PSScriptRoot\build-agritwin.ps1"
java --module-path $javaFxLib --add-modules javafx.controls,javafx.fxml -cp ".;$sqliteJar" AgriTwinZM

$ErrorActionPreference = "Stop"

# Central build script so the app can be compiled from the terminal without retyping module settings.
$javaFxLib = "C:\JAVAFX\javafx-sdk-25.0.2\lib"
$sqliteJar = "sqlite-jdbc-3.42.0.0.jar"
$sources = @(
    "AgriTwinZM.java",
    "Application.java",
    "DatabaseManager.java",
    "Maize.java",
    "SimulationDataManager.java",
    "SupplyDemandEngine.java",
    "Tomato.java"
)

javac --module-path $javaFxLib --add-modules javafx.controls,javafx.fxml -cp ".;$sqliteJar" $sources

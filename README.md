# calorieconcious
Calorie Conscious
Requires Java JDK 17+ and internet on first run. No Maven installation required.
Open this folder in VS Code, open Terminal > New Terminal, run: sh run.sh
Open http://localhost:8080. Stop with Ctrl+C.
To retain old records, stop the old server, back up its food.db and copy it into this folder before starting. Existing records are assigned Other automatically.
Clear selected date removes only that day's records. Edit and Delete operate on individual records.

Running on Windows

Ensure the Java Development Kit is installed.

Open the project folder in Visual Studio Code.

Open a new terminal.

Compile the Java backend using:

javac -cp "lib/*" -d bin Main.java

Start the Java server using:

java -cp "bin;lib/*" Main

Open your web browser and navigate to:

http://localhost:8080

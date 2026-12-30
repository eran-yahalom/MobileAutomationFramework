# Mobile Automation Framework — Setup & Run Guide

This guide covers what to install and where, how `pom.xml` wires dependencies (TestNG, Cucumber, Guice, Appium, Allure), how to run tests for a **real device** vs. **emulator/simulator**, and where to read Appium logs.

---

## 1. What to Install & Where (macOS)

| Tool / Component | Recommended Install Method | Typical Location / Path | Verification Command |
| :--- | :--- | :--- | :--- |
| **Java (JDK 21)** | Homebrew (`brew install openjdk@21`) | `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home` | `java -version` |
| **Maven (`mvn`)** | Homebrew (`brew install maven`) | `/opt/homebrew/bin/mvn` | `mvn -version` |
| **Node.js & Appium** | Homebrew/npm (`brew install node && npm i -g appium`) | `/opt/homebrew/bin/appium` (or `/usr/local/bin/appium`) | `appium -v` |
| **Android SDK & ADB** | Android Studio / SDK Manager | `~/Library/Android/sdk` (`platform-tools/adb`) | `adb devices` |
| **IntelliJ IDEA** | JetBrains Toolbox / DMG | `/Applications/IntelliJ IDEA.app` | Open project & check JDK 21 |
| **Allure CLI** (optional for local report open) | Homebrew (`brew install allure`) | `/opt/homebrew/bin/allure` | `allure --version` |

### Shell Environment Variables (`~/.zshrc`)
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:/opt/homebrew/bin:$PATH"
```
Reload with `source ~/.zshrc`.

---

## 2. Dependencies, TestNG & Allure in `pom.xml`

Keep your core test stack aligned in `pom.xml`:
- **Appium Java Client** (`io.appium:java-client`)
- **Cucumber + Guice** (`io.cucumber:cucumber-java`, `io.cucumber:cucumber-testng`, `io.cucumber:cucumber-guice`, `com.google.inject:guice`)
- **TestNG** (`org.testng:testng`) + `maven-surefire-plugin` pointing to your suite XML (e.g., `src/test/resources/testRunner-android.xml`)
- **Allure** (`io.qameta.allure:allure-cucumber7-jvm` / `allure-testng` + `allure-maven` plugin if generating reports via Maven)

### Example `pom.xml` Snippet (Verify Versions Against Your Repo)
```xml
<properties>
  <maven.compiler.release>21</maven.compiler.release>
  <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  <allure.results.directory>${project.build.directory}/allure-results</allure.results.directory>
</properties>

<dependencies>
  <dependency>
    <groupId>io.appium</groupId>
    <artifactId>java-client</artifactId>
    <version>9.3.0</version>
  </dependency>
  <dependency>
    <groupId>org.testng</groupId>
    <artifactId>testng</artifactId>
    <version>7.10.2</version>
    <scope>test</scope>
  </dependency>
  <dependency>
    <groupId>io.qameta.allure</groupId>
    <artifactId>allure-cucumber7-jvm</artifactId>
    <version>2.29.0</version>
  </dependency>
</dependencies>

<build>
  <plugins>
    <plugin>
      <groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-surefire-plugin</artifactId>
      <version>3.5.1</version>
      <configuration>
        <systemPropertyVariables>
          <allure.results.directory>${allure.results.directory}</allure.results.directory>
        </systemPropertyVariables>
      </configuration>
    </plugin>
  </plugins>
</build>
```

---

## 3. Configuration (`src/test/resources/global.properties`)

Ensure there are no trailing typos (such as a period after `8204`):

```properties
default.env=qa1
platform=android
#platform=ios

realDevice=true
android.udid=f1aaaa8d
android.emulator.udid=emulator-5554
ios.udid=A61883F1-D2C5-46E0-99E6-462DF145AC38

default.appium.port=4723
real.device.appium.port=4725
android.emulator.system.port=8200
android.real.system.port=8204
```

---

## 4. How to Run Tests (Real Device vs. Simulator/Emulator)

Lifecycle routing is handled in `AppiumDriverProvider` + `AppiumServerStarter` (no `Before launch` Appium hook required):
- **`realDevice=true`** -> UDID `f1aaaa8d`, Appium port `4725`, `systemPort` `8204`
- **`realDevice=false`** -> UDID `emulator-5554`, Appium port `4723`, `systemPort` `8200`

### A. IntelliJ IDEA (Right-Click on `.feature` or Scenario)
1. Check **Run -> Edit Configurations -> Edit configuration templates... -> Cucumber Java** and remove hardcoded port/UDID VM overrides so `global.properties` stays the source of truth.
2. Set `realDevice=true` (real device) or `realDevice=false` (emulator/simulator) in `global.properties`.
3. Right-click a Scenario or `.feature` file and click **Run**.

### B. Command Line (`mvn test` / TestNG)
```bash
# Real device (uses global.properties or explicit override)
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml -DrealDevice=true

# Emulator / simulator
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml -DrealDevice=false

# Filter a specific Cucumber tag
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml -DrealDevice=false -Dcucumber.filter.tags="@login"
```

### C. Allure Report
```bash
# Generate and open report from Maven Surefire / Cucumber results
allure serve target/allure-results
```

---

## 5. Where to See Appium Logs & Diagnostics

```bash
# Real device Appium server log (port 4725)
tail -f /tmp/appium-4725.log

# Emulator/simulator Appium server log (port 4723)
tail -f /tmp/appium-4723.log

# Check which PIDs are listening on 4725 and 4723
lsof -iTCP:4725,4723 -sTCP:LISTEN

# Verify health endpoints
curl -fsS http://127.0.0.1:4725/status
curl -fsS http://127.0.0.1:4723/status

# Stop background Appium servers when done
lsof -tiTCP:4725,4723 -sTCP:LISTEN | xargs kill
```

If a log file is missing, confirm the `redirectOutput(...)` path in `AppiumServerStarter.java` or check whether an Appium instance was already running before the test started.
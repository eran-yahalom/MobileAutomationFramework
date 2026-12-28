#!/usr/bin/env bash
set -euo pipefail

PLATFORM="${1:-android}"
TAGS="${TAGS:-@login}"
ALLURE_MODE="${ALLURE_MODE:-serve}" # serve | generate | none
PORT=4725
UDID="f1aaaa8d"
APPIUM_URL="http://127.0.0.1:${PORT}"
APPIUM_LOG="target/appium-${PORT}.log"
ALLURE_RESULTS="target/allure-results"
ALLURE_REPORT="target/allure-report"
PROJECT_ROOT="/Users/eranyahalom/IdeaProjects/MobileAutomationFramework"

cd "${PROJECT_ROOT}"
mkdir -p target

# 1. ניקוי פורט 4725 לפני ההרצה
EXISTING_PIDS="$(lsof -tiTCP:${PORT} -sTCP:LISTEN 2>/dev/null || true)"
if [[ -n "${EXISTING_PIDS}" ]]; then
  echo "Stopping existing processes on port ${PORT}: ${EXISTING_PIDS}"
  kill -9 ${EXISTING_PIDS} 2>/dev/null || true
  sleep 1
fi

# 2. אימות חיבור מכשיר פיזי
if [[ "${PLATFORM}" == "android" ]]; then
  adb start-server >/dev/null 2>&1 || true
  if ! adb devices | grep -qE "^${UDID}[[:space:]]+device$"; then
    echo "ERROR: Android device ${UDID} is not connected in 'device' state."
    adb devices
    exit 1
  fi
fi

# 3. הרמת Appium על פורט 4725 וניקוי אוטומטי ביציאה
appium --address 127.0.0.1 --port "${PORT}" --relaxed-security >"${APPIUM_LOG}" 2>&1 &
APPIUM_PID=$!

cleanup() {
  if kill -0 "${APPIUM_PID}" 2>/dev/null; then
    kill "${APPIUM_PID}" 2>/dev/null || true
    wait "${APPIUM_PID}" 2>/dev/null || true
  fi
}
trap cleanup EXIT

for _ in $(seq 1 30); do
  if curl -fsS "${APPIUM_URL}/status" >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

if ! curl -fsS "${APPIUM_URL}/status" >/dev/null 2>&1; then
  echo "ERROR: Appium failed to start on ${APPIUM_URL}. Last log lines:"
  tail -n 40 "${APPIUM_LOG}" || true
  exit 1
fi

# 4. הרצת Maven (לא עוצרת את Allure אם יש כשלים)
set +e
mvn clean test \
  -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml \
  -Dplatform="${PLATFORM}" \
  -Dudid="${UDID}" \
  -Dappium.url="${APPIUM_URL}" \
  -Djava.net.preferIPv4Stack=true \
  -Dcucumber.filter.tags="${TAGS}"
MVN_EXIT=$?
set -e

# 5. הפקת / פתיחת דוח Allure
if [[ -d "${ALLURE_RESULTS}" ]] && compgen -G "${ALLURE_RESULTS}/*" >/dev/null; then
  case "${ALLURE_MODE}" in
    serve)
      allure serve "${ALLURE_RESULTS}" || true
      ;;
    generate)
      allure generate "${ALLURE_RESULTS}" -o "${ALLURE_REPORT}" --clean || true
      ;;
    none)
      echo "Skipping Allure report (ALLURE_MODE=none)"
      ;;
  esac
else
  echo "WARN: No Allure results found in ${ALLURE_RESULTS}"
fi

exit "${MVN_EXIT}"
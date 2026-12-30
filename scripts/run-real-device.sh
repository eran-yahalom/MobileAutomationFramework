#!/usr/bin/env bash
set -euo pipefail

export PATH="/opt/homebrew/bin:/usr/local/bin:${PATH}"

FIRST_ARG="${1:-android}"
case "${FIRST_ARG}" in
  appium-real|appium-emu|ensure-appium)
    MODE="${FIRST_ARG}"
    PLATFORM="android"
    ;;
  *)
    MODE="${MODE:-run}"
    PLATFORM="${FIRST_ARG}"
    ;;
esac

TAGS="${TAGS:-@login}"
ALLURE_MODE="${ALLURE_MODE:-serve}" # serve | generate | none
PROJECT_ROOT="/Users/eranyahalom/IdeaProjects/MobileAutomationFramework"
PROPS_FILE="${PROJECT_ROOT}/src/test/resources/global.properties"
ALLURE_RESULTS="target/allure-results"
ALLURE_REPORT="target/allure-report"

cd "${PROJECT_ROOT}"
mkdir -p target

get_prop() {
  local key="$1"
  if [[ -f "${PROPS_FILE}" ]]; then
    grep -E "^[[:space:]]*${key}[[:space:]]*=" "${PROPS_FILE}" \
      | tail -n 1 \
      | cut -d'=' -f2- \
      | xargs || true
  fi
}

kill_listen_port() {
  local port="$1"
  local label="$2"
  local pids
  pids="$(lsof -tiTCP:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
  if [[ -n "${pids}" ]]; then
    echo "Stopping existing ${label} processes on port ${port}: ${pids}"
    kill ${pids} 2>/dev/null || true
    sleep 1
    pids="$(lsof -tiTCP:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
    [[ -n "${pids}" ]] && kill -9 ${pids} 2>/dev/null || true
  fi
}

cleanup_android_forward() {
  local udid="$1"
  local sys_port="$2"
  adb -s "${udid}" forward --remove "tcp:${sys_port}" >/dev/null 2>&1 || true
}

prepare_android_target() {
  local udid="$1"
  local sys_port="$2"
  local require_connected="$3"

  adb start-server >/dev/null 2>&1 || true
  if [[ "${require_connected}" == "true" ]]; then
    if ! adb devices | grep -qE "^${udid}[[:space:]]+device$"; then
      echo "ERROR: Android target ${udid} is not connected in 'device' state."
      adb devices
      exit 1
    fi
  fi
  cleanup_android_forward "${udid}" "${sys_port}"
  kill_listen_port "${sys_port}" "systemPort"
}

wait_for_appium() {
  local url="$1"
  local log_file="$2"

  for _ in $(seq 1 30); do
    if curl -fsS "${url}/status" >/dev/null 2>&1; then
      return 0
    fi
    sleep 1
  done

  echo "ERROR: Appium failed to start on ${url}. Last log lines:"
  tail -n 40 "${log_file}" || true
  return 1
}

start_appium_detached() {
  local udid="$1"
  local port="$2"
  local sys_port="$3"
  local log_file="$4"
  local require_connected="$5"

  kill_listen_port "${port}" "Appium"
  if [[ "${PLATFORM}" == "android" ]]; then
    prepare_android_target "${udid}" "${sys_port}" "${require_connected}"
  fi

  : >"${log_file}"
  echo "Starting Appium (udid=${udid}) on http://127.0.0.1:${port} (systemPort=${sys_port})"
  nohup appium --address 127.0.0.1 --port "${port}" --relaxed-security </dev/null >"${log_file}" 2>&1 &
  APPIUM_PID=$!

  if ! wait_for_appium "http://127.0.0.1:${port}" "${log_file}"; then
    exit 1
  fi
}

run_appium_only_mode() {
  local udid="$1"
  local port="$2"
  local sys_port="$3"
  local log_file="$4"

  start_appium_detached "${udid}" "${port}" "${sys_port}" "${log_file}" "false"
  adb devices | grep -E "^${udid}[[:space:]]+device$" || true
  lsof -iTCP:"${port}" -sTCP:LISTEN || true
  echo "Streaming ${log_file} (Ctrl+C exits log tail; Appium stays running)"
  exec tail -f "${log_file}"
}

resolve_target_from_props() {
  local prop_real real_device
  prop_real="$(get_prop "realDevice")"
  real_device="${REAL_DEVICE:-${prop_real:-true}}"

  if [[ "${real_device}" == "true" ]]; then
    TARGET_REAL_DEVICE="true"
    TARGET_UDID="${UDID:-$(get_prop "android.udid")}"
    TARGET_UDID="${TARGET_UDID:-f1aaaa8d}"
    TARGET_PORT="${PORT:-$(get_prop "real.device.appium.port")}"
    TARGET_PORT="${TARGET_PORT:-4725}"
    TARGET_SYS_PORT="${SYSTEM_PORT:-8204}"
    TARGET_OTHER_PORT="4723"
    TARGET_OTHER_SYS_PORT="8200"
    TARGET_LOG="/tmp/appium-4725.log"
  else
    TARGET_REAL_DEVICE="false"
    TARGET_UDID="${UDID:-$(get_prop "android.emulator.udid")}"
    TARGET_UDID="${TARGET_UDID:-emulator-5554}"
    TARGET_PORT="${PORT:-$(get_prop "default.appium.port")}"
    TARGET_PORT="${TARGET_PORT:-4723}"
    TARGET_SYS_PORT="${SYSTEM_PORT:-8200}"
    TARGET_OTHER_PORT="4725"
    TARGET_OTHER_SYS_PORT="8204"
    TARGET_LOG="/tmp/appium-4723.log"
  fi
}

ensure_matching_appium() {
  resolve_target_from_props
  local url="http://127.0.0.1:${TARGET_PORT}"

  if curl -fsS "${url}/status" >/dev/null 2>&1; then
    echo "Matching Appium already running on ${url} (realDevice=${TARGET_REAL_DEVICE})"
    trap - EXIT
    exit 0
  fi

  kill_listen_port "${TARGET_OTHER_PORT}" "opposite Appium"
  kill_listen_port "${TARGET_OTHER_SYS_PORT}" "opposite systemPort"
  cleanup_android_forward "${TARGET_UDID}" "${TARGET_OTHER_SYS_PORT}"

  start_appium_detached "${TARGET_UDID}" "${TARGET_PORT}" "${TARGET_SYS_PORT}" "${TARGET_LOG}" "false"
  trap - EXIT
  exit 0
}

case "${MODE}" in
  ensure-appium)
    ensure_matching_appium
    ;;
  appium-real)
    run_appium_only_mode "f1aaaa8d" "4725" "8204" "/tmp/appium-4725.log"
    ;;
  appium-emu)
    run_appium_only_mode "emulator-5554" "4723" "8200" "/tmp/appium-4723.log"
    ;;
esac

resolve_target_from_props
REAL_DEVICE="${TARGET_REAL_DEVICE}"
UDID="${TARGET_UDID}"
PORT="${TARGET_PORT}"
SYSTEM_PORT="${TARGET_SYS_PORT}"

APPIUM_URL="http://127.0.0.1:${PORT}"
APPIUM_LOG="target/appium-${UDID}-${PORT}.log"

APPIUM_PID=""
cleanup() {
  if [[ -n "${APPIUM_PID}" ]] && kill -0 "${APPIUM_PID}" 2>/dev/null; then
    kill "${APPIUM_PID}" 2>/dev/null || true
    wait "${APPIUM_PID}" 2>/dev/null || true
  fi
  if [[ "${PLATFORM}" == "android" ]]; then
    cleanup_android_forward "${UDID}" "${SYSTEM_PORT}"
  fi
}
trap cleanup EXIT

start_appium_detached "${UDID}" "${PORT}" "${SYSTEM_PORT}" "${APPIUM_LOG}" "true"

set +e
mvn clean test \
  -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml \
  -Dplatform="${PLATFORM}" \
  -DrealDevice="${REAL_DEVICE}" \
  -Dudid="${UDID}" \
  -DsystemPort="${SYSTEM_PORT}" \
  -Dappium.url="${APPIUM_URL}" \
  -Djava.net.preferIPv4Stack=true \
  -Dcucumber.filter.tags="${TAGS}"
MVN_EXIT=$?
set -e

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
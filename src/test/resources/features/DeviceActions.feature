@device
Feature: Device Wi-Fi and Bluetooth controls

  Background:
    Given user clear and relaunches app again

  Scenario: Remain logged in after we lock/unlock screen
    When user clicks on standard user link
    And user clicks on the login button
    And user locks the device screen for 3 seconds
    Then The user should see the products page header

  Scenario: Remain logged in after relaunch app again
    When user clicks on standard user link
    And user clicks on the login button
    And user clear and relaunches app again
    Then The user should see the products page header

  Scenario: Fail login after disconnect internet (airplane mode)
    When user turns airplane mode on
    And user clicks on standard user link
    And user clicks on the login button
    Then user see the correct error message for "no internet" scenario

  Scenario: Login successfully after restart to internet
    When user turns airplane mode on
    And user clicks on standard user link
    And user clicks on the login button
    And user see the correct error message for "no internet" scenario
    And user turns airplane mode off
    And user clicks on the login button
    Then The user should see the products page header

  Scenario: Log in successfully with only wifi off
    When user turns Wi-Fi off
    And user clicks on standard user link
    And user clicks on the login button
    Then The user should see the products page header

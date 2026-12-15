@webView
Feature: WebView page

  Background:
    Given user is successfully logged in
    And user clicks on menu icon
    And The user navigates to the "WEBVIEW" screen

  Scenario: Navigate to google site
    When user enters a URL: "www.google.com"
    And user clicks on go to site button
    Then google logo is visible

  Scenario: navigate to invalid URL
    When user enters a URL: "google.com"
    And user clicks on go to site button
    Then user should see the invalid site error message

  Scenario: Check that we can open menu when we are in the web page
    When user enters a URL: "www.google.com"
    And user clicks on go to site button
    And google logo is visible
    And user clicks on menu icon
    When The user navigates to the "WEBVIEW" screen
    Then user is in webview page





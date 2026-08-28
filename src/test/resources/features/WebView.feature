@webView
Feature: WebView page

  Background:
    Given user is successfully logged in
    And user clicks on menu icon
    And The user navigates to the "WEBVIEW" screen

  Scenario: Navigate to google site
    When user enters a valid URL: "www.google.com"
    And user clicks on go to site button
    Then google logo is visible


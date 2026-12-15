@footer
Feature: Check footer component

  Background:
    Given user is successfully logged in
    And user scroll to footer

  Scenario: User clicks on social media faceBook link
    When user clicks on social media "facebook" link
      
      
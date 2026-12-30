how to run the Android app tests

1. run appium from terminal by writing appium
2. open android studio > click on more actions link > click on virtual device manager
3. select the wanted device
4. click on the play button
5. see the emulator open
6. go to testRunner.xml and see that the android launchers are there
7. go to global.parameters and check that we are on android(platform=android)
6. run the test from inteliij

how to run
1. this runs  @login tests on ios:
   mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner.xml -Dplatform=ios "-Dcucumber.filter.tags=@login
2. run 2 devices parallel (need 2 devices with diff ports on testRunner.xml)
   mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner.xml -Dplatform=ios -DthreadCount=2 "-Dcucumber.filter.tags=@login"
3. run all ios launchers
   mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner.xml -Dplatform=ios -DthreadCount=1 -Dcucumber.filter.tags=
4. running ios and android launchers together
   mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner.xml -DthreadCount=2 "-Dcucumber.filter.tags=@login"

how to find selectors

1. run the appium server
2. open android studio and run the required device
3. now the inspector can mirror the android studio device and find the mirrored page selectors
2. open appium inspector
2. go to saved capability sets
3. select the device (android/ios)
4. open it
5. now just click on appium studio app button/field and see the selector

how to run ios tests

1. run appium server from terminal (type: appium)
2. go to driverManager class and pull the ios UUID
3. in terminal run the UUID with : xcrun simctl boot A61883F1-02C5-46E0-99E6-4620F145AC38 && open -a Simulator
4. note: in the example i used UUID: A61883F1-02C5-46E0-99E6-4620F145AC38
5. the simulator should open
6. note : to see if the simulator is connected you can run : xcrun simctl list devices booted
7. run same emulator (with the same UUID) from appium inspector
8. go to testRunner.xml and see that the ios launchers are there and UIID is correct and the port is 8201(not same as android port)
9. make sure that UUID is same in testRunner.xml,driverManager and the appium inspector
7. go to global.parameters and check that we are on android(platform=ios)
6. run the test from inteliij


run ios/android xml
1. mvn clean test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-android.xml -Dplatform=android -Dappium.url=http://127.0.0.1:4725/ -Djava.net.preferIPv4Stack=true "-Dcucumber.filter.tags=@login"
2. mvn clean test -Dsurefire.suiteXmlFiles=src/test/resources/testRunner-ios.xml -Dplatform=ios -Dappium.url=http://127.0.0.1:4723/ -Djava.net.preferIPv4Stack=true "-Dcucumber.filter.tags=@login"


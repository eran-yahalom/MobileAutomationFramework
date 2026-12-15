package automation.configurations;

import automation.di.AppiumDriverProvider;
import com.google.inject.AbstractModule;
import io.appium.java_client.AppiumDriver;
import io.cucumber.guice.ScenarioScoped;

public class MobileGuiceModule extends AbstractModule {

    @Override
    protected void configure() {
        bind(AppiumDriver.class)
                .toProvider(AppiumDriverProvider.class)
                .in(ScenarioScoped.class);
    }
}
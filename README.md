# LaunchDarkly Sample App for Android (Kotlin)

## Requirements

* Android Studio 2025.1 or higher
* LaunchDarkly Flags:
  - **First Feature**, key: `first-feature`
  - **Second Feature**, key: `second-feature`
  - **Third Feature**, key: `third-feature`

## Setup

To get started, clone this repo locally

```
git clone https://github.com/launchdarkly-labs/ld-sample-app-android.git
cd ld-sample-app-android
```

Add LaunchDarkly keys

* In Android Studio, open LDSampleAppAndroid folder.
* Navigate to `app/res/raw`
* Right-click on teh `secretsexample.properties` file and click **Rename...**
* Replace `secretsexample` with `secrets` and click **Refactor**
* In the `secrets,properties` file, replace the fake mobile key with your LaunchDarkly mobile key


## Run

To run the app:

* In Android Studio, navigate in the menu to Run->Run 'app'

Enjoy!

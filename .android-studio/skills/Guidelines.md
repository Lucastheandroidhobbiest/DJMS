# step 1: check for updates routines
- when I chime in, to report my readiness to guide you, you should check the roadmap, where I may have written our goals and my wishes
- update your plan, with a date included, when you've checked the roadmap

# Step 2: debugging & UI visual inspection routine
- Always take a screenshot (`take_screenshot`) and inspect UI state (`ui_state`) to visually check layout alignment, button rendering, and screen formatting.
- Walk through the whole app, using human-like device inputs (`adb_shell_input` / tap / scroll) to test features and inspect what happens on screen.
- Always check logcat (`read_logcat`) to diagnose stack traces when errors or crashes are reported.
- Trace the issue, fix the code line or layout constraint, and resolve the problem.
- Perform at least two background tests (`./gradlew app:testDebugUnitTest` & `app:assembleDebug`) to confirm your code works before deployment to my device.
- Verify that your task fulfilled my demand/request in the chat, roadmap, or task plan.

# Step 3: confirmation routine
- Give me clearance to check my phone or tablet, when you've deployed the app to my devices.
- Take note of my feedback, add it to the plan file, and follow the debugging procedure any time I complain or request new things.
- When I'm happy with the new feature, or fix of a current - make sure to send it to our Github repository.

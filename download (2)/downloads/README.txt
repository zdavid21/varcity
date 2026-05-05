Remote loader JAR + Fabric pre-launch
======================================

1. Upload your built loader JAR here as:

   loader.jar

2. In Admin → Build Settings, set:
   - Loader download key (required)
   - Optional Chain header (if your client expects it, same as your old flow)

3. API for the mod (POST):

   https://varcity.lol/api/loader-download.php

   Headers:
     X-Varcity-Loader-Key: <same as admin setting>
     Content-Type: application/json

   Body:
     {"hwid":"<raw machine id; same as license API — server normalizes if used there>"}

4. Java example (Fabric PreLaunch + your VarcityJarLoader for encrypted JARs):

   examples/fabric-prelaunch/

5. Cursor on another machine: copy-paste prompts + secrets template:

   examples/cursor-handoff/

# Submission

**Name:** Shwetkumar Ramteke  
**College:** [Confirmation pending]  
**Email:** [Confirmation pending]

## 1. Status

All six endpoints and the React interface are implemented. On JDK 25, all 35 JUnit cases passed, including 10,000 seeded operations in one reference test and five concurrent HTTP cases. The production build passed with Node 24. Chrome tests covered exact 64-bit transport, validation, ordering, rapid actions, recovery after a lost response, and widths from 375 to 1440 pixels. A separate live run checked 27 HTTP responses.

The stack lives in one process and resets on restart. Changes from another browser appear on reload or the next state update. With more time I would keep the browser scenarios in an automated regression suite and test other browsers.

## 2. Problems found in the starter code

| # | What was wrong | How you found it | How you fixed it |
|---|----------------|------------------|------------------|
| 1 | Dev mode used 8090 while Vite forwarded to 8080. | Compared application.properties with vite.config.js. | Removed the override and verified the proxy. |
| 2 | PushRequest used a 32-bit int and could not enforce a JSON string. | Compared the field with the request contract. | Check the original JSON token, syntax and range before pushing. |
| 3 | StackState used numeric items, top and min. | Inspected the Java field types. | Convert values to decimal strings and keep size numeric. |
| 4 | Number(input) could round large integers and sent a numeric token. | Inspected api.js against the precision requirement. | Send the original string and use BigInt only for local range checks. |
| 5 | Rendering in API order put the bottom first onscreen. | Traced the example through the JSX map. | Reverse a copy for display. |
| 6 | Index zero was marked TOP in bottom-first data. | Compared the condition to the state contract. | Mark the first displayed row after reversing. |
| 7 | The catch-all mapper returned 500 even for client exceptions reaching it. | Read the unconditional serverError branch. | Preserve client responses and explicitly return JSON for 400 and 409. |
| 8 | Initial reads and pushes could overlap and failures were unhandled. | Traced both promise handlers. | Guard requests immediately, cancel obsolete reads and resync after errors. |
| 9 | Stack methods and endpoints were unfinished, with no atomic snapshot strategy. | Inspected the stubs and separate snapshot reads. | Implemented the stack and locked compound operations on one shared instance. |
| 10 | JBoss Threads could not reset thread locals in the JDK 25 test JVM. | The test log showed IllegalAccessError even with passing assertions. | Opened java.lang for Surefire only and verified a clean shutdown. |
| 11 | The shutdown trap sent TERM to itself repeatedly. | The isolated startup log printed Stopping many times on interrupt. | Disable re-entry before signaling the group. |

## 3. Design decisions

Two primitive long arrays hold values and the minimum at each depth. Push records the smaller of the new value and the previous minimum. Pop reduces the size, exposing the correct previous minimum even for duplicates. This avoids arithmetic overflow. Both arrays double when full, so occasional O(n) copies cost amortized O(1) per push. Pop, peek, min, size and clear take O(1). Clear retains capacity for reuse.

One application-scoped resource owns the stack. A single monitor covers each change and the O(n) defensive snapshot so another request cannot change the result halfway through. JSON serialization uses the detached snapshot after the lock is released.

The API accepts only canonical ASCII decimal strings and checks range with Long.parseLong. JavaScript Number cannot represent every long exactly. React keeps strings throughout, checks range with BigInt and displays server responses. An immediate request guard prevents overlapping mutations. If a response is lost, a GET checks what happened without repeating the mutation.

## 4. AI usage

I used ChatGPT Codex to analyze the README and supplied instructions, identify starter defects, implement the Java and React code, write tests, run HTTP and browser checks, debug issues, review the solution and draft this document.

The first AI-assisted test setup missed a Java 25 module access requirement. The assertions passed, but checking the console revealed worker cleanup exceptions. Codex added the JVM option to Surefire and reran the suite to verify that those errors disappeared. The initial live API check also ran during a Quarkus reload and got a refused connection. It was repeated after startup completed.

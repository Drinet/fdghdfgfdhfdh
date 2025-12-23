# Building the AntiXray Plugin

## Requirements

- Java 21 or higher
- Maven 3.6 or higher
- Paper 1.21.1 server

## Build Instructions

1. Open a terminal in the project directory

2. Run the Maven build:
   ```bash
   mvn clean package
   ```

3. The compiled plugin JAR will be in the `target/` directory:
   ```
   target/AntiXray-1.0.0.jar
   ```

4. Copy the JAR to your server's `plugins/` folder:
   ```bash
   cp target/AntiXray-1.0.0.jar /path/to/server/plugins/
   ```

## Server Configuration

After building, configure Paper's anti-xray:

1. Edit `paper-global.yml` in your server directory

2. Add or modify the anti-xray section:
   ```yaml
   anticheat:
     anti-xray:
       enabled: true
       engine-mode: 2
       max-block-height: 64
       update-radius: 2
       lava-obscures: true
       use-permission: false
   ```

3. Restart your server

## Verification

Check server console for:
```
[AntiXray] Anti-Xray monitoring enabled!
[AntiXray] Protected ore types: 19
```

Test with `/antixray status` (requires OP permission)

## Troubleshooting

- **Plugin not found**: Verify JAR is in plugins folder and server restarted
- **Xray still works**: Ensure Paper's anti-xray is enabled in paper-global.yml
- **Not on Paper**: This plugin requires Paper 1.21.1 or later

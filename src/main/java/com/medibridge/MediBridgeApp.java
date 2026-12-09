package com.medibridge;

import com.medibridge.cli.MediBridgeConsoleApp;
import com.medibridge.server.MediBridgeHttpServer;
import com.medibridge.service.MediBridgeContext;
import com.medibridge.util.EnvLoader;

/**
 * Main entrypoint for MediBridge Java OOP Edition.
 * Supports:
 *   --server (default): Starts the Java HTTP REST & Static Server on PORT (default 3000)
 *   --cli: Launches the interactive Java Console OOP Application
 *   --both: Starts the HTTP server in background and opens the Console CLI
 */
public class MediBridgeApp {
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0].trim().toLowerCase() : "--server";
        int port = Integer.parseInt(EnvLoader.getOrDefault("PORT", "3000"));
        MediBridgeContext ctx = new MediBridgeContext();

        if ("--cli".equals(mode)) {
            new MediBridgeConsoleApp(ctx).run();
            return;
        }

        MediBridgeHttpServer server = new MediBridgeHttpServer(ctx, port);
        server.start();
        System.out.println("MediBridge Java OOP Server listening on http://localhost:" + port);
        System.out.println("Gemini AI: " + (ctx.getAiService().isConfigured() ? "CONFIGURED" : "OFFLINE FALLBACK MODE (set GEMINI_API_KEY in .env)"));

        if ("--both".equals(mode)) {
            new MediBridgeConsoleApp(ctx).run();
            server.stop();
        } else {
            Thread.currentThread().join();
        }
    }
}

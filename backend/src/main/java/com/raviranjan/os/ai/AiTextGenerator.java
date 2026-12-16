package com.raviranjan.os.ai;

/**
 * Text generation port for the owner-facing AI Studio.
 *
 * <p>Separate from the public assistant: that one answers questions about the portfolio, this one
 * drafts content the owner has to review. Kept behind an interface so the model provider stays
 * swappable and so tests can run without a key.</p>
 */
public interface AiTextGenerator {

    /** True when the provider is configured with a key. */
    boolean isConfigured();

    /**
     * Drafts text for the given instruction. Returns the draft only — nothing is written to the
     * owner's content here.
     */
    Draft generate(String instruction, String context, int maxTokens);

    record Draft(String text, String model, int inputChars, int outputChars) {
    }
}

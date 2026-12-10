/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease.config;

/**
 * Small, dependency-free configuration holder for the extension.
 */
public final class NeteaseConfig {

    private boolean neteaseEnabled = true;
    private String floodgateClientVersion = "3.10";
    private double textDisplayNameHeight = 1.4;
    private boolean onlyNeteaseClients;
    private String disconnectMessage = "This server only accepts NetEase clients.";
    private boolean debugMode;
    private boolean requireObtEnvironment;
    private int resourcePackChunkDelayMs = 200;
    private boolean allowPcClients;
    private boolean allowSingleChain;
    private java.util.Set<String> trustedRelayAddresses = java.util.Set.of();
    private int singleChainPackStackDelayMs = 2000;
    private int singleChainPackFallbackMs = 3000;
    private int singleChainPackMaxWaitMs = 10000;
    private boolean singleChainResendChunks = true;
    private boolean filterUnknownItems = true;
    private boolean stripItemNbt = false;
    private java.util.Set<String> extraItemNbt = java.util.Set.of();
    private boolean translateNeteaseNames = false;

    public boolean neteaseEnabled() {
        return neteaseEnabled;
    }

    public String floodgateClientVersion() {
        return floodgateClientVersion;
    }

    public double textDisplayNameHeight() {
        return textDisplayNameHeight;
    }

    public boolean onlyNeteaseClients() {
        return onlyNeteaseClients;
    }

    public String disconnectMessage() {
        return disconnectMessage;
    }

    public boolean debugMode() {
        return debugMode;
    }

    public boolean requireObtEnvironment() {
        return requireObtEnvironment;
    }

    public int resourcePackChunkDelayMs() {
        return resourcePackChunkDelayMs;
    }

    public boolean allowPcClients() {
        return allowPcClients;
    }

    public boolean allowSingleChain() {
        return allowSingleChain;
    }

    public java.util.Set<String> trustedRelayAddresses() {
        return trustedRelayAddresses;
    }

    public int singleChainPackStackDelayMs() {
        return singleChainPackStackDelayMs;
    }

    public int singleChainPackFallbackMs() {
        return singleChainPackFallbackMs;
    }

    public int singleChainPackMaxWaitMs() {
        return singleChainPackMaxWaitMs;
    }

    public boolean singleChainResendChunks() {
        return singleChainResendChunks;
    }

    public boolean filterUnknownItems() {
        return filterUnknownItems;
    }

    public boolean stripItemNbt() {
        return stripItemNbt;
    }

    public java.util.Set<String> extraItemNbt() {
        return extraItemNbt;
    }

    public boolean translateNeteaseNames() {
        return translateNeteaseNames;
    }

    void setNeteaseEnabled(boolean value) {
        this.neteaseEnabled = value;
    }

    void setFloodgateClientVersion(String value) {
        this.floodgateClientVersion = value;
    }

    void setTextDisplayNameHeight(double value) {
        this.textDisplayNameHeight = value;
    }

    void setOnlyNeteaseClients(boolean value) {
        this.onlyNeteaseClients = value;
    }

    void setDisconnectMessage(String value) {
        this.disconnectMessage = value;
    }

    void setDebugMode(boolean value) {
        this.debugMode = value;
    }

    void setRequireObtEnvironment(boolean value) {
        this.requireObtEnvironment = value;
    }

    void setResourcePackChunkDelayMs(int value) {
        this.resourcePackChunkDelayMs = value;
    }

    void setAllowPcClients(boolean value) {
        this.allowPcClients = value;
    }

    void setAllowSingleChain(boolean value) {
        this.allowSingleChain = value;
    }

    void setTrustedRelayAddresses(java.util.Set<String> value) {
        this.trustedRelayAddresses = value;
    }

    void setSingleChainPackStackDelayMs(int value) {
        this.singleChainPackStackDelayMs = value;
    }

    void setSingleChainPackFallbackMs(int value) {
        this.singleChainPackFallbackMs = value;
    }

    void setSingleChainPackMaxWaitMs(int value) {
        this.singleChainPackMaxWaitMs = value;
    }

    void setSingleChainResendChunks(boolean value) {
        this.singleChainResendChunks = value;
    }

    void setFilterUnknownItems(boolean value) {
        this.filterUnknownItems = value;
    }

    void setStripItemNbt(boolean value) {
        this.stripItemNbt = value;
    }

    void setExtraItemNbt(java.util.Set<String> value) {
        this.extraItemNbt = value;
    }

    void setTranslateNeteaseNames(boolean value) {
        this.translateNeteaseNames = value;
    }
}

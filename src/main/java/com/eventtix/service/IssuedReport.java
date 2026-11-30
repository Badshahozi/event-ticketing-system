package com.eventtix.service;

/** A finished report: a file name, its content type and the text. */
public record IssuedReport(String filename, String contentType, String content) { }

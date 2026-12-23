package com.microthon.global.link;

/**
 * 외부 주소의 응답.
 *
 * @param url 리다이렉트를 따라간 뒤의 마지막 주소
 * @param contentType 응답에 없으면 null
 * @param truncated 상한을 넘어 앞부분만 받았는지
 */
record ExternalLinkResponse(
    int status, String url, String contentType, byte[] body, boolean truncated) {}

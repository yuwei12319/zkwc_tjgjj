package com.zhhr.filter;

import com.zhhr.util.HttpUtils;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * XSS漏洞解决，过滤请求参数中的javascript特殊字符
 * 2024/07
 */
public class XssHttpServletRequest extends HttpServletRequestWrapper {

    private static final Logger logger = Logger.getLogger(XssHttpServletRequest.class);

    public XssHttpServletRequest(HttpServletRequest request) {
        super(request);
    }

    @Override
    public String getParameter(String name) {
        String value = super.getParameter(name);
        if(StringUtils.isNotBlank(value)) {
            value = encodeHtml(value);
        }
        return value;
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if(values != null) {
            for(int i = 0; i < values.length; i++) {
                String value = values[i];
                if(StringUtils.isNotBlank(value)) {
                    value = encodeHtml(value);
                }
                values[i] = value;
            }
        }
        return values;
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> params = super.getParameterMap();
        Map<String, String[]> map = new LinkedHashMap<>();
        if(params != null) {
            for(String key : params.keySet()) {
                String[] values = params.get(key);
                for(int i = 0; i < values.length; i++) {
                    String value = values[i];
                    if(StringUtils.isNotBlank(value)) {
                        value = encodeHtml(value);
                    }
                    values[i] = value;
                }
                map.put(key , values);
            }
        }
        return map;
    }

    @Override
    public String getHeader(String name) {
        String value = super.getHeader(name);
        if(StringUtils.isNotBlank(value)) {
            value = encodeHtml(value);
        }
        return value;
    }

    private String encodeHtml(String input) {
        //return StringEscapeUtils.escapeHtml4(input);
//        return input.replaceAll("&", "&amp;").replaceAll("\"", "&quot;").
//                replaceAll("'", "&#x27").replaceAll("<", "&lt;").
//                replaceAll(">", "&gt;").replaceAll("<script[^>]*?>.*?</script>", "");
        return HttpUtils.filterJSKeyword(input);
    }

}

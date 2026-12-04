package com.zhhr.util;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;


/**
 * 组织机构
 */
public class OrgService {

    private static Logger logger = Logger.getLogger(OrgService.class);

    /** 当前分组织机构标识代码 */
    protected static String branchOrgCode = "";

    /** 总组织机构标识代码 */
    protected static String headOrgCode = "";

    /** 总组织机构标识代码 */
    protected static String headOrgAddr = "";

    /**
     * 是否是总组织机构
     * true: 总组织机构
     */
    protected static boolean isHeadOrg = false;

    /** DEFAULT总组织机构标识代码 */
    public static final String DEFAULT_HEAD_ORG_CODE = "ZHJG";  //总行机构


    /**
     * Init
     */
    public static void init() {
        isHeadOrg = headOrgCode().equals(DEFAULT_HEAD_ORG_CODE) || (StringUtils.equals(headOrgCode(), "") && StringUtils.equals(branchOrgCode(), ""));
        if(isHeadOrg) {
            logger.info("Is head organization: " + headOrgCode);
        } else {
            logger.info("Is branch organization: " + branchOrgCode);
        }
        headAddress();
    }

    /**
     * 当前分组织机构标识代码
     */
    protected static String branchOrgCode() {
        if(StringUtils.isBlank(branchOrgCode)) {
            branchOrgCode = ParamUtil.getParamValue("BRANCH_ORG_CODE") + "";
            if(branchOrgCode.equals("") || branchOrgCode.equalsIgnoreCase("null")) {
                branchOrgCode = "";
            }
            logger.info("Get parameter of branch Org code: " + branchOrgCode);
        }
        return branchOrgCode;
    }

    /**
     * 总组织机构标识代码
     */
    protected static String headOrgCode() {
        if(StringUtils.isBlank(headOrgCode)) {
            headOrgCode = ParamUtil.getParamValue("HEAD_ORG_CODE") + ""; //总组织机构标识代码
            if(headOrgCode.equals("") || headOrgCode.equalsIgnoreCase("null")) {
                headOrgCode = "";
            }
            logger.info("Get parameter of head Org code: " + headOrgCode);
        }
        return headOrgCode;
    }

    /**
     * 总组织机构地址
     */
    protected static String headAddress() {
        if (StringUtils.isBlank(headOrgAddr)) {
            headOrgAddr = ParamUtil.getParamValue("HEAD_ORG_ADDRESS") + ""; //总组织机构地址
            if (headOrgAddr.equalsIgnoreCase("null")) {
                headOrgAddr = "";
            }
            logger.info("Get parameter of head service address: " + headOrgAddr);
        }
        return headOrgAddr;
    }


}

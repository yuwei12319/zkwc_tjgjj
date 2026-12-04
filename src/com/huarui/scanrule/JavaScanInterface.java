package com.huarui.scanrule;

public abstract interface JavaScanInterface
{
  

  public abstract boolean matching(String paramString)
    throws Exception;

  public abstract void setParam(Object paramObject);
}
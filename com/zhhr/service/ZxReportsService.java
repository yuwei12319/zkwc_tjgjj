package com.zhhr.service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

import com.zhhr.entity.ZxTmDetail;

public interface ZxReportsService {
	//测试整批换数脱敏
	public List<ZxTmDetail> dgDeseDetail();
	//ODS季度脱敏
	public List<ZxTmDetail> dg1DeseDetail();
	//日常申请
	public List<ZxTmDetail> dg2DeseDetail();	
	//汇总报表展现
	public List<ZxTmDetail> dgCollectDetail();
	//导出详细报表展现
	public ByteArrayOutputStream exportDesc(Integer page,Integer page1,Integer page2,Integer rows);
	//导出脱敏汇总
	public ByteArrayOutputStream exportCollect(Integer page,Integer rows);
}

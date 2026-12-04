package com.zhhr.controller.conf;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;
import org.apache.log4j.Logger;
import org.apache.thrift.transport.TTransportException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ScanSuccessRateSummary;
import com.zhhr.entity.ScanTaskItemTotalSummary;
import com.zhhr.entity.ScanTaskRuntimeSummary;
import com.zhhr.entity.SensitiveColRateSummary;
import com.zhhr.entity.SensitiveItemRateSummary;
import com.zhhr.entity.SensitiveItemTotalRateSummary;
import com.zhhr.entity.SensitiveTypeRateSummary;
import com.zhhr.entity.SensitiveTypeTotalRateSummary;
import com.zhhr.service.ScanSummaryService;

@Controller
@RequestMapping("/task/scanSummary")
public class ScanSummaryController extends BaseController {

	private static Logger logger = Logger.getLogger(ScanSummaryController.class);
	//小数点保留位数
	private static final String PATTERN="0.00";
	// 源个数
	private static final String SOURCE_KEY = "sources";
//	    详细列表
	private static final String DETAIL_KEY = "details";
//	    表个数
	private static final String TABLE_KEY = "tables";
//	    字段总数
	private static final String FIELD_KEY = "fields";
	// 敏感字段数
	private static final String SENFIELD_KEY = "senfields";
	// 比率
	private static final String RATE_KEY = "rates";
//	    柱形图
	private static final String LINESOURCE_KEY = "linesources";
	private static final String LINETABLES_KEY = "linetables";
	private static final String LINEFIELDS_KEY = "linefields";
	private static final String LINESENFIELD_KEY = "linesenfields";
	private static final String LINERATES_KEY = "linerates";
	// 总计
	private static final String LINETOTALELENAMES_KEY = "linetotalelenames";
	private static final String LINETOTALSUMALLCOL_KEY = "linetotalsumallcol";
	private static final String LINETOTALSUMCOL_KEY = "linetotalsumcol";
	private static final String LINETOTALELERATE_KEY = "linetotalelerate";

	private static final String LINESUMSOURCE_KEY = "linesumsources";
	private static final String LINESUMFIELDS_KEY = "linesumfields";
	private static final String LINESUMSENFIELD_KEY = "linesumsenfields";
	private static final String LINESUMRATES_KEY = "linesumrates";

	private static final String SUCESSRATESUM_KEY = "sucessratesum";
	private static final String SUCESSRATESUCESS_KEY = "sucessratesucess";
	private static final String SUCESSRATEFAIL_KEY = "sucessratefail";
	private static final String SUCESSRATERUNNING_KEY = "sucessraterunning";
	private static final String SUCESSRATEFAILRATE_KEY = "sucessratefailrate";
	private static final String SUCESSRATEPIE_KEY = "sucessratepie";

	private static final String LESS60SENFIELD_KEY = "less60senfields";
	private static final String LINELESS60SENFIELD_KEY = "lineless60senfields";
	private static final String LINELESS60RATES_KEY = "lineless60rates";
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Resource
	private ScanSummaryService scanSummaryService;

	// @Resource
	// private DBScan dbScan;

	// 1.1 敏感字段占比统计
	@RequestMapping("/getSensitiveColRateSummaryList")
	public void getSensitiveColRateSummaryList() {
		// 获取当前登录用户
		//Users user = (Users) this.session.getAttribute("user");
		List<SensitiveColRateSummary> list = scanSummaryService.getSensitiveColRateSummaryList("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);

		// 处理前端需要的json串
		DecimalFormat df = new DecimalFormat(PATTERN);// 格式化小数
		Map<String, Object> returnMap = new HashMap<String, Object>();

		int tablecount = 0;
		int fieldcount = 0;
		int senfieldscount = 0;
		List<List<Object>> details = new ArrayList<List<Object>>();
		List<String> linesources = new ArrayList<String>();
		List<Integer> linetables = new ArrayList<Integer>();
		List<Integer> linefields = new ArrayList<Integer>();
		List<Integer> linesenfields = new ArrayList<Integer>();
		List<Double> linesenrates = new ArrayList<Double>();

		for (SensitiveColRateSummary colRate : list) {
			// detail
			List<Object> line = new ArrayList<Object>();
			line.add(colRate.getSourceName());
			line.add(colRate.getMediaType());
			line.add(colRate.getCountTable());
			line.add(colRate.getCountCol());
			line.add(colRate.getCountElementCol());
			line.add(df.format(colRate.getElementColRate()) + " %");
			details.add(line);
			//
			tablecount += colRate.getCountTable();
			fieldcount += colRate.getCountCol();
			senfieldscount += colRate.getCountElementCol();
			// 柱状图
			linesources.add(colRate.getSourceName());
			linetables.add(colRate.getCountTable());
			linefields.add(colRate.getCountCol());
			linesenfields.add(colRate.getCountElementCol());
			linesenrates.add(colRate.getElementColRate());
		}
		// 详情
		returnMap.put(DETAIL_KEY, details);
		// 源个数
		returnMap.put(SOURCE_KEY, list.size());
		// 表个数
		returnMap.put(TABLE_KEY, tablecount);
//		        字段个数
		returnMap.put(FIELD_KEY, fieldcount);
//		        敏感字段数
		returnMap.put(SENFIELD_KEY, senfieldscount);
//		        百分比

		
		String rate = fieldcount == 0 ? "0" : df.format((double) senfieldscount / fieldcount * 100);
		returnMap.put(RATE_KEY, Double.valueOf(rate));
		// ----------------------------------------
		returnMap.put(LINESOURCE_KEY, linesources);
		returnMap.put(LINETABLES_KEY, linetables);
		returnMap.put(LINEFIELDS_KEY, linefields);
		returnMap.put(LINESENFIELD_KEY, linesenfields);
		returnMap.put(LINERATES_KEY, linesenrates);
		this.easyui_outJson(returnMap);
	}

	// 1.2 敏感类型占比统计
	@RequestMapping("/getSensitiveTypeRateSummaryList")
	public void getSensitiveTypeRateSummaryList() {
		// 获取当前登录用户
		//Users user = (Users) this.session.getAttribute("user");
		List<SensitiveTypeRateSummary> list = scanSummaryService.getSensitiveTypeRateSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	// 1.3 敏感类型总体占比统计
	@RequestMapping("/getSensitiveTypeTotalRateSummaryList")
	public void getSensitiveTypeTotalRateSummaryList() {
		// 获取当前登录用户
		List<SensitiveTypeTotalRateSummary> list = scanSummaryService.getSensitiveTypeTotalRateSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	@RequestMapping("/getSensitiveTypeAllRateSummaryList")
	//
	public void getSensitiveTypeAllRateSummaryList() {
		List<SensitiveTypeRateSummary> list = scanSummaryService.getSensitiveTypeRateSummary("1");
		//
		Map<String, Object> returnMap = new HashMap<String, Object>();
		Set<String> sourcecount = new HashSet<String>();
		int tablecount = 0;
		int fieldcount = 0;
		int senfieldscount = 0;
		List<String> linesources = new ArrayList<String>();
		List<Integer> linetables = new ArrayList<Integer>();
		List<Integer> linefields = new ArrayList<Integer>();
		List<Integer> linesenfields = new ArrayList<Integer>();
		List<Double> linesenrates = new ArrayList<Double>();
		DecimalFormat df = new DecimalFormat(PATTERN);// 格式化小数
		// detail
		List<List<Object>> details = new ArrayList<List<Object>>();
		for (SensitiveTypeRateSummary summary : list) {
			// detail
			List<Object> line = new ArrayList<Object>();
			line.add(summary.getSourceName());
			line.add(summary.getMediaType());
			line.add(summary.getCountTable());
			line.add(summary.getSumCol());
			line.add(summary.getCountElementCol());
			line.add(summary.getElementType());
			line.add(df.format(summary.getElementColRate()) + " %");
			details.add(line);
			sourcecount.add(summary.getSourceName());
			tablecount += summary.getCountTable();
			fieldcount += summary.getSumCol();
			senfieldscount += summary.getCountElementCol();

			// 柱状图
			linesources.add(summary.getSourceName());
			linetables.add(summary.getCountTable());
			linefields.add(summary.getSumCol());
			linesenfields.add(summary.getCountElementCol());
			linesenrates.add(Double.valueOf(df.format(summary.getElementColRate())));

		}
		// 总体占比
		List<SensitiveTypeTotalRateSummary> totaillist = scanSummaryService.getSensitiveTypeTotalRateSummary("1");
		ArrayList<String> linetotalelenames = new ArrayList<String>();
		ArrayList<Integer> linetotalsumallcol = new ArrayList<Integer>();
		ArrayList<Integer> linetotalsumcol = new ArrayList<Integer>();
		ArrayList<Double> linetotalelerate = new ArrayList<Double>();
		for (SensitiveTypeTotalRateSummary summary : totaillist) {
			linetotalelenames.add(summary.getElementType());
			linetotalsumallcol.add(summary.getSumAllCol());
			linetotalsumcol.add(summary.getSumCol());
			linetotalelerate.add(Double.valueOf(df.format(summary.getElementColRate())));
		}
		// 详情
		returnMap.put(DETAIL_KEY, details);
		// 源个数
		returnMap.put(SOURCE_KEY, sourcecount.size());
		// 表个数
		returnMap.put(TABLE_KEY, tablecount);
//        字段个数
		returnMap.put(FIELD_KEY, fieldcount);
//        敏感字段数
		returnMap.put(SENFIELD_KEY, senfieldscount);
//        百分比

		
		String rate = fieldcount == 0 ? "0" : df.format((double) senfieldscount / fieldcount * 100);
		returnMap.put(RATE_KEY, Double.valueOf(rate));
		// 占比
		returnMap.put(LINESOURCE_KEY, linesources);
		returnMap.put(LINETABLES_KEY, linetables);
		returnMap.put(LINEFIELDS_KEY, linefields);
		returnMap.put(LINESENFIELD_KEY, linesenfields);
		returnMap.put(LINERATES_KEY, linesenrates);

		// 总体占比
		returnMap.put(LINETOTALELENAMES_KEY, linetotalelenames);
		returnMap.put(LINETOTALSUMALLCOL_KEY, linetotalsumallcol);
		returnMap.put(LINETOTALSUMCOL_KEY, linetotalsumcol);
		returnMap.put(LINETOTALELERATE_KEY, linetotalelerate);

		this.easyui_outJson(returnMap);
	}

	// 1.4敏感项比配率统计表
	@RequestMapping("/getSensitiveItemRateSummaryList")
	public void getSensitiveItemRateSummaryList() {
		// 获取当前登录用户
		List<SensitiveItemRateSummary> list = scanSummaryService.getSensitiveItemRateSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	// 1.5敏感项总体匹配率统计表
	@RequestMapping("/getSensitiveItemTotalRateSummaryList")
	public void getSensitiveItemTotalRateSummaryList() {
		// 获取当前登录用户
		List<SensitiveItemTotalRateSummary> list = scanSummaryService.getSensitiveItemTotalRateSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	@RequestMapping("/getSensitiveItemAllRateSummaryList")
	public void getSensitiveItemAllRateSummaryList() {
		List<SensitiveItemRateSummary> list = scanSummaryService.getSensitiveItemRateSummary("1");
		//List<Collection<Object>> lists = new ArrayList<>();
		// Set<String> sourcecount=new HashSet<String>();
		// Set<String> tablecount=new HashSet();
		int tablecount = 0;
		int fieldcount = 0;
		int senfieldscount = 0;
		List<String> linesources = new ArrayList<String>();
		List<Integer> linetables = new ArrayList<Integer>();
		List<Integer> linefields = new ArrayList<Integer>();
		List<Integer> linesenfields = new ArrayList<Integer>();
		List<Double> linesenrates = new ArrayList<Double>();
		DecimalFormat df = new DecimalFormat(PATTERN);// 格式化小数
		// detail
		List<List<Object>> details = new ArrayList<List<Object>>();
		for (SensitiveItemRateSummary summary : list) {
			List<Object> line = new ArrayList<Object>();
			line.add(summary.getSourceName());
			line.add(summary.getMediaType());
			line.add(summary.getCountTable());
			line.add(summary.getSumCol());
			line.add(summary.getLess60sum());
			line.add(summary.getGreater60sum());
			line.add(df.format(summary.getLess60sumRate()) + " %");
			details.add(line);

			tablecount += summary.getCountTable();
			fieldcount += summary.getSumCol();
			senfieldscount += summary.getLess60sum();
			linesources.add(summary.getSourceName());
			linefields.add(summary.getSumCol());
			linesenfields.add(summary.getLess60sum());
			linesenrates.add(Double.valueOf(df.format(summary.getLess60sumRate())));
		}
		// 总体
		List<SensitiveItemTotalRateSummary> totallist = scanSummaryService.getSensitiveItemTotalRateSummary("1");
		// 滚动列表
		List<String> linesumsources = new ArrayList<String>();
		List<Integer> linesumfields = new ArrayList<Integer>();
		List<Integer> linesumsenfields = new ArrayList<Integer>();
		List<Double> linesumenrates = new ArrayList<Double>();
		for (SensitiveItemTotalRateSummary summary : totallist) {
			linesumsources.add(summary.getDataBase());
			linesumfields.add(summary.getSumCol());
			linesumsenfields.add(summary.getLess60sum());
			linesumenrates.add(summary.getLess60sumRate());
		}

		// ----------------------------------------------------------------------------------------------

		Map<String, Object> returnMap = new HashMap<String, Object>();
		// 详情
		returnMap.put(DETAIL_KEY, details);
		// 源个数
		returnMap.put(SOURCE_KEY, list.size());
		// 表个数
		returnMap.put(TABLE_KEY, tablecount);
//        字段个数
		returnMap.put(FIELD_KEY, fieldcount);
//        敏感字段数
		returnMap.put(SENFIELD_KEY, senfieldscount);
//        百分比

	
		String rate = fieldcount==0?"0":df.format((double) senfieldscount / fieldcount * 100);
		returnMap.put(RATE_KEY, Double.valueOf(rate));
		// ----------------------------------------
		returnMap.put(LINESOURCE_KEY, linesources);
		returnMap.put(LINETABLES_KEY, linetables);
		returnMap.put(LINEFIELDS_KEY, linefields);
		returnMap.put(LINESENFIELD_KEY, linesenfields);
		returnMap.put(LINERATES_KEY, linesenrates);

		returnMap.put(LINESUMSOURCE_KEY, linesumsources);
		returnMap.put(LINESUMFIELDS_KEY, linesumfields);
		returnMap.put(LINESUMSENFIELD_KEY, linesumsenfields);
		returnMap.put(LINESUMRATES_KEY, linesumenrates);
		this.easyui_outJson(returnMap);
	}

	// 1.6扫描成功率统计表
	@RequestMapping("/getScanSuccessRateSummaryList")
	public void getScanSuccessRateSummaryList() {
		// 获取当前登录用户
		List<ScanSuccessRateSummary> list = scanSummaryService.getScanSuccessRateSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	// 1.7扫描任务执行时间统计
	@RequestMapping("/getScanTaskRuntimeSummaryList")
	public void getScanTaskRuntimeSummaryList() {
		// 获取当前登录用户
		List<ScanTaskRuntimeSummary> list = scanSummaryService.getScanTaskRuntimeSummary("1");
		// List<ScanTaskBean>
		// list=scanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		// this.outJsonArray(list);
		this.easyui_outJsonList(list);
	}

	@RequestMapping("/getScanTaskSummaryList")
	public void getScanTaskSummaryList() {
		// 扫描任务执行时间统计
		List<ScanTaskRuntimeSummary> list = scanSummaryService.getScanTaskRuntimeSummary("1");

		Map<String, Object> returnMap = new HashMap<String, Object>();
		Set<String> tablecount = new HashSet<String>();
		int fieldcount = 0;
		int senfieldscount = 0;
		List<String> linesources = new ArrayList<String>();
		List<Integer> linetables = new ArrayList<Integer>();
		List<Integer> linefields = new ArrayList<Integer>();
		List<Integer> linesenfields = new ArrayList<Integer>();
		List<Double> linesenrates = new ArrayList<Double>();
		DecimalFormat df = new DecimalFormat(PATTERN);// 格式化小数
		// detail
		List<List<Object>> details = new ArrayList<List<Object>>();
		for (ScanTaskRuntimeSummary summary : list) {
			// detail
			List<Object> detailline = new ArrayList<Object>();
			detailline.add(summary.getSourceName());
			detailline.add(summary.getDataBase());
			detailline.add(summary.getCountTable());
			detailline.add(summary.getSumCol());
			detailline.add(summary.getCountMore15minute());
			detailline.add(df.format(summary.getMore15Rate())+" %");
			details.add(detailline);
			// 柱形图
			linesources.add(summary.getSourceName());
			linefields.add(summary.getCountScanTask());
			linesenfields.add(summary.getCountMore15minute());
			linesenrates.add(Double.valueOf(df.format(summary.getMore15Rate())));
		}
		// 1.6扫描成功率统计表
		List<ScanSuccessRateSummary> successlist = scanSummaryService.getScanSuccessRateSummary("1");

		for (ScanSuccessRateSummary summary : successlist) {
			// detail
			returnMap.put(SUCESSRATESUM_KEY, summary.getSumScanTask());
			returnMap.put(SUCESSRATESUCESS_KEY, summary.getSumSucScanTask());
			returnMap.put(SUCESSRATEFAIL_KEY, summary.getSumFailScanTask());
			returnMap.put(SUCESSRATERUNNING_KEY, summary.getSumRunningScanTask());
			returnMap.put(SUCESSRATEFAILRATE_KEY, df.format(summary.getFailRate()));

			List<Map<String, Object>> successratepieList = new ArrayList<Map<String, Object>>();
			HashMap<String, Object> successratepieMap = new HashMap<String, Object>();
			successratepieMap.put("value", summary.getSumSucScanTask());
			successratepieMap.put("name", "成功任务数");
			successratepieList.add(successratepieMap);
			successratepieMap = new HashMap<String, Object>();
			successratepieMap.put("value", summary.getSumFailScanTask());
			successratepieMap.put("name", "失败任务数");
			successratepieList.add(successratepieMap);
			successratepieMap = new HashMap<String, Object>();
			successratepieMap.put("value", summary.getSumRunningScanTask());
			successratepieMap.put("name", "执行中任务数");
			successratepieList.add(successratepieMap);
			returnMap.put(SUCESSRATEPIE_KEY, successratepieList);
		}
		// 详情
		returnMap.put(DETAIL_KEY, details);
		// 源个数
		returnMap.put(SOURCE_KEY, list.size());
		// 表个数
		returnMap.put(TABLE_KEY, tablecount);
//	        字段个数
		returnMap.put(FIELD_KEY, fieldcount);
//	        敏感字段数
		returnMap.put(SENFIELD_KEY, senfieldscount);
//	        百分比

		
		String rate = fieldcount == 0 ? "0" : df.format((double) senfieldscount / fieldcount * 100);
		returnMap.put(RATE_KEY, Double.valueOf(rate));
		// ----------------------------------------
		returnMap.put(LINESOURCE_KEY, linesources);
		returnMap.put(LINETABLES_KEY, linetables);
		returnMap.put(LINEFIELDS_KEY, linefields);
		returnMap.put(LINESENFIELD_KEY, linesenfields);
		returnMap.put(LINERATES_KEY, linesenrates);
		this.easyui_outJson(returnMap);
	}

	// 1.8扫描任务分类型总体统计表
	@RequestMapping("/getScanTaskItemTotalSummaryList")
	public void getScanTaskItemTotalSummaryList() {
		// 获取当前登录用户
		List<ScanTaskItemTotalSummary> list = scanSummaryService.getScanTaskItemTotalSummary("1");

		int tablecount = 0;
		int fieldcount = 0;
		int senfieldscount = 0;
		int less60senfieldscount = 0;
		List<String> linesources = new ArrayList<String>();
		List<Integer> linetables = new ArrayList<Integer>();
		List<Integer> linefields = new ArrayList<Integer>();
		List<Integer> linesenfields = new ArrayList<Integer>();
		List<Integer> lineless60senfields = new ArrayList<Integer>();

		List<Double> linesenrates = new ArrayList<Double>();
		List<Double> lineless60senrates = new ArrayList<Double>();
		
		//
		DecimalFormat df = new DecimalFormat(PATTERN);// 格式化小数
		// detail
		List<List<Object>> details = new ArrayList<List<Object>>();
		for (ScanTaskItemTotalSummary summary : list) {
			List<Object> detailline = new ArrayList<Object>();
			detailline.add(summary.getDataBase());
			detailline.add(summary.getCountAllTable());
			detailline.add(summary.getCountCol());
			detailline.add(df.format(summary.getCountElementCol())+" %");
			detailline.add(summary.getColElementRate());
			detailline.add(summary.getLessthanorequal60());
			detailline.add(df.format(summary.getLess60elementRate())+" %");
			details.add(detailline);
			tablecount += summary.getCountAllTable();
			fieldcount += summary.getCountCol();
			senfieldscount += summary.getCountElementCol();
			less60senfieldscount += summary.getLessthanorequal60();
			// -----------------------------------------------------------------
			// 敏感字段占比
			linesources.add(summary.getDataBase());
			linefields.add(summary.getCountCol());
			linesenfields.add(summary.getCountElementCol());
			linesenrates.add(Double.valueOf(df.format(summary.getColElementRate())));
			// 匹配率低于60%的字段数
			// 匹配率比例
			lineless60senfields.add(summary.getLessthanorequal60());
			lineless60senrates.add(Double.valueOf(df.format(summary.getLess60elementRate())));
		}
		Map<String, Object> returnMap = new HashMap<String, Object>();
		// 详情
		returnMap.put(DETAIL_KEY, details);
		// 源个数
		returnMap.put(SOURCE_KEY, list.size());
		// 表个数
		returnMap.put(TABLE_KEY, tablecount);
//	        字段个数
		returnMap.put(FIELD_KEY, fieldcount);
//	        敏感字段数
		returnMap.put(SENFIELD_KEY, senfieldscount);
		returnMap.put(LESS60SENFIELD_KEY, less60senfieldscount);

//	        百分比

		
		String rate = fieldcount==0?"0":df.format((double) senfieldscount / fieldcount * 100);
		
		returnMap.put(RATE_KEY, Double.valueOf( rate));
		// ----------------------------------------
		returnMap.put(LINESOURCE_KEY, linesources);
		returnMap.put(LINETABLES_KEY, linetables);
		returnMap.put(LINEFIELDS_KEY, linefields);
		returnMap.put(LINESENFIELD_KEY, linesenfields);

		returnMap.put(LINERATES_KEY, linesenrates);
		returnMap.put(LINELESS60SENFIELD_KEY, lineless60senfields);
		returnMap.put(LINELESS60RATES_KEY, lineless60senrates);

		this.easyui_outJson(returnMap);
	}

}

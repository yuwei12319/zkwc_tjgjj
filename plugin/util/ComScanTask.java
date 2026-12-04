package plugin.util;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.beanutils.BeanUtils;

import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.ScanTaskBean;

public class ComScanTask {

	// 判断可否扫描合并
	public String checkBySourceTemplateScanNoSopStatusMask(List<ScanTaskBean> list) {
		Set<String> sourceIdSet = new HashSet<String>();// 源必须相同
		Set<String> templateIdSet = new HashSet<String>();// 模板必须相同
		// Set<String>tabownerSet=new HashSet<String>();
		// Set<String>sopSet=new HashSet<String>();
		// Set<String>statusSet=new HashSet<String>();
		// Set<String>scanwaySet=new HashSet<String>();
		String result = "";
		for (int i = 0; i < list.size(); i++) {
			ScanTaskBean scanTaskBean = list.get(i);
			sourceIdSet.add(scanTaskBean.getSourceId().trim());
			templateIdSet.add(scanTaskBean.getTemplateId().trim());
			// tabownerSet.add(scanTaskBean.getTabowners().trim());
			// sopSet.add(scanTaskBean.getCreateName().trim());
			// statusSet.add(scanTaskBean.getStatus()+"");
			// scanwaySet.add(scanTaskBean.getScanWay()+"");
		}
		if (sourceIdSet.size() > 1) {
			result += "数据源";
		}
		/*if (templateIdSet.size() > 1) {
			result += "|模板";
		}*/
		// if(tabownerSet.size()>1){
		// result+="|扫描用户";
		// }
		// if(sopSet.size()>1){
		// result+="|操作人员";
		// }
		// if(statusSet.size()>1){
		// result+="|状态";
		// }
		// if(scanwaySet.size()>1){
		// result+="|方式";
		// }
		if (result.length() > 0) {
			result += " 不同";
		}
		return result;
	}

	public ScanTask change(List<ScanTaskBean> list, String userId) {
		ScanTask bean = new ScanTask();
		Set<String> sourceIdSet = new HashSet<String>();
		//Set<String> templateIdSet = new HashSet<String>();
		Set<String> configwaySet = new HashSet<String>();
		Set<String> scanwaySet = new HashSet<String>();
		Set<String> scantypeSet = new HashSet<String>();
		Set<String> statusSet = new HashSet<String>();
		Set<String> tabownerSet = new HashSet<String>();
		// Set<String>attr1Set=new HashSet<String>();
		// Set<String>attr2Set=new HashSet<String>();
		Set<String> threadSet = new HashSet<String>();
		Set<String> businesstypeSet = new HashSet<String>();
		String temp = "";
		for (int i = 0; i < list.size(); i++) {
			ScanTaskBean tmpBean = list.get(i);
			sourceIdSet.add(tmpBean.getSourceId().trim());
			//templateIdSet.add(tmpBean.getTemplateId().trim());
			temp +=tmpBean.getTemplateId().trim()+"&"+tmpBean.getScanTaskName()+",";
			configwaySet.add(1 + "");// 自动扫描
			scanwaySet.add(tmpBean.getScanWay() + "");// 1全量2增量
			scantypeSet.add(1 + "");// 1数据库2文件
			statusSet.add(tmpBean.getStatus() + "");// 0初始化 size()>1==0
			String[] split = tmpBean.getTabowners().trim().split(",");
			for (int j = 0; j < split.length; j++) {
				tabownerSet.add(split[j].trim());
			}
			// attr1Set.add(tmpBean.getAttribute1().trim());// 按用户扫描1表扫描2导入扫描
			// attr2Set.add(tmpBean.getAttribute2().trim());//1定时2手工 size()>1==2
			threadSet.add(tmpBean.getThreadCount() + "");
			businesstypeSet.add(tmpBean.getBusinessType() + "");// 1，部分数据2列名全匹配3列米模糊
																// size()>1==2
			// last_update_date=now
			// creation_date=now
			// created_by=userid 创建者
			// scan_no=1887 扫描号
			// attribute3 merge
		}
		bean.setAttribute3("MERGE");
		bean.setBusinessType(Integer.valueOf(getValBySet(businesstypeSet, "businesstypeSet")));
		bean.setConfigWay(1);
		bean.setCreatedBy(userId);
		bean.setCreationDate(new Date());
		bean.setLastUpdateDate(new Date());
		bean.setScanNo("");
		bean.setScanType(1);
		bean.setScanWay(Integer.valueOf(getValBySet(scanwaySet, "scanwaySet")));
		bean.setSourceTargetId(getValBySet(sourceIdSet, "sourceIdSet"));
		bean.setStatus(Integer.valueOf(getValBySet(statusSet, "statusSet")));
		bean.setTabowners(getValBySet(tabownerSet, "tabownerSet"));
		bean.setTemplateId(temp);
		bean.setThreadCount(Integer.valueOf(getValBySet(threadSet, "threadSet")));
		return bean;
	}

	private String getValBySet(Set<String> set, String name) {
		if (set.size() == 1) {
			for (String str : set) {
				return str;
			}
		} else {
			if (name.contains("businesstypeSet")) {
				return 2 + "";
			}
			if (name.contains("scanwaySet")) {
				return 1 + "";
			}
			if (name.contains("statusSet")) {
				return 0 + "";
			}
			if (name.contains("threadSet")) {
				int i = 1;
				for (String str : set) {
					if (Integer.valueOf(str) > i) {
						i = Integer.valueOf(str);
					}
				}
				return i + "";
			}
			if (name.contains("tabownerSet")) {
				String tmp = "";
				for (String str : set) {
					tmp += str + ",";
				}
				return tmp.substring(0, tmp.length() - 1);
			}
		}
		return null;
	}

	public List<String> checkRepeat(List<ScanResultsBean> lists) {
		Set<String> set = new HashSet<String>();
		Set<String> setList = new HashSet<String>();
		List<String> list = new ArrayList<String>();
		List<String> listResultId = new ArrayList<String>();
		List<String> validResultId = new ArrayList<String>();
		List<String> noValidResultId = new ArrayList<String>();
		Map<String, List<String>> map = new HashMap<String, List<String>>();
		// 敏感级别 attribite3 匹配率 attribute1
		// String attr3=scanResultsBean.getAttribute3();//优先级
		// String attr1=scanResultsBean.getAttribute1();//匹配率；
		// 1，获取重复tabowner+tablename+colname
		for (int i = 0; i < lists.size(); i++) {
			ScanResultsBean scanResultsBean = lists.get(i);
			String tabowner = scanResultsBean.getTableOwner().trim();
			String tablename = scanResultsBean.getTableName().trim();
			String colname = scanResultsBean.getColumnName().trim();
			if (set.contains(tabowner + tablename + colname)) {
				//list.add(tabowner + tablename + colname);
				setList.add(tabowner + tablename + colname);
			}
			set.add(tabowner + tablename + colname);
		}
		for (String str : setList) {
			list.add(str);
		}
		// 2，获取重复所有scanResultsId value=map
		List<String> att3att1 = new ArrayList<String>();
		for (int i = 0; i < list.size(); i++) {
			for (int j = 0; j < lists.size(); j++) {
				ScanResultsBean scanResultsBean = lists.get(j);
				String resultId = scanResultsBean.getScanResultsId().trim();
				String tabowner = scanResultsBean.getTableOwner().trim();
				String tablename = scanResultsBean.getTableName().trim();
				String colname = scanResultsBean.getColumnName().trim();
				String attr3 = scanResultsBean.getAttribute3();// 优先级
				String attr1 = scanResultsBean.getAttribute1();// 匹配率；
				if(attr1!=null&&attr1.endsWith("%")){
					attr1=attr1.substring(0, attr1.length()-1);
				}
				if ((tabowner + tablename + colname).equals(list.get(i))) {
					listResultId.add(resultId);
					att3att1.add((attr3==null||attr3.length() == 0 ? "0" : attr3) + "," + (attr1==null||attr1.length() == 0 ? "0" : attr1) + "," + resultId);
				}
			}
			if (att3att1.size() > 0) {
				map.put(list.get(i), att3att1);
			}
			att3att1 = new ArrayList<String>();
		}
		// 3，按优先级/ 精确匹配率获取scanResultsId
		for (List<String> v : map.values()) {
			Set<String> set3 = new HashSet<String>();
			Set<String> set1 = new HashSet<String>();
			for (int i = 0; i < v.size(); i++) {
				String[] split = v.get(i).split(",");
				if (split[0].trim().equals("one") || split[0].trim().equals("two") || split[0].trim().equals("three") || split[0].trim().equals("four")) {
					set3.add(split[0].trim());
				}
				set1.add(split[1]);
			}
			if (set3.size() > 1) {
				// one two three four
				if (set3.contains("one")) {
					// 获取resultId
					for (int i = 0; i < v.size(); i++) {
						String[] split = v.get(i).split(",");
						if (split[0].trim().equals("one")) {
							validResultId.add(split[2]);
						}
					}
				} else if (set3.contains("two")) {
					// 获取resultId
					for (int i = 0; i < v.size(); i++) {
						String[] split = v.get(i).split(",");
						if (split[0].trim().equals("two")) {
							validResultId.add(split[2]);
						}
					}
				} else if (set3.contains("three")) {
					// 获取resultId
					for (int i = 0; i < v.size(); i++) {
						String[] split = v.get(i).split(",");
						if (split[0].trim().equals("three")) {
							validResultId.add(split[2]);
						}
					}
				} else if (set3.contains("four")) {
					// 获取resultId
					for (int i = 0; i < v.size(); i++) {
						String[] split = v.get(i).split(",");
						if (split[0].trim().equals("four")) {
							validResultId.add(split[2]);
						}
					}
				}
			} else {
				if (set1.size() > 1) {
					String reg="^\\d+\\.?\\d*\\%?$";
					Double max = 0.0;
					int a=0;
					for (String set1v : set1) {
						if (set1v.matches(reg)&&Double.valueOf(set1v)> max) {
							max = Double.valueOf(set1v);
							a++;
						}
					}
					// 获取resultId
					for (int i = 0; i < v.size(); i++) {
						String[] split = v.get(i).split(",");
						if (a!=0&&split[1].matches(reg)&&Double.valueOf(max).compareTo(Double.valueOf(split[1])) == 0) {//无法获取最大
							validResultId.add(split[2]);
						}
					}
				} else {
					// 随机resultiD
					if (set3.size() == 0) {
						int a = 0;
						for (int i = 0; i < v.size(); i++) {
							String[] split = v.get(0).split(",");
							if (a == 0) {
								validResultId.add(split[2]);
								a++;
							}
						}
					} else {
						int a = 0;
						for (int i = 0; i < v.size(); i++) {
							//System.out.println(v.get(i));
							if (a == 0 && v.get(i).split(",")[0].equals("one") || v.get(i).split(",")[0].equals("two")
									|| v.get(i).split(",")[0].equals("three") || v.get(i).split(",")[0].equals("four")) {
								validResultId.add(v.get(i).split(",")[2]);
								a++;
							}
						}
					}
				}
			}
		}
		// 4,获取noValidResultId
		for (int i = 0; i < listResultId.size(); i++) {
			if (!validResultId.contains(listResultId.get(i).trim())) {
				//System.out.println(listResultId.get(i));
				noValidResultId.add(listResultId.get(i));
			}
		}
		return noValidResultId;
	}

	public boolean isRepName(List<ScanTaskBean> nameList, String combinName) {
		for (ScanTaskBean scanTaskBean : nameList) {
			if(combinName.equals(scanTaskBean.getScanTaskName().trim())){
				return true;
			}
		}
		return false;
	}

	public List<ScanResultsBean> changeScanResultIdAndScanTaskId(List<ScanResultsBean> lists, String uuid) {
		List<ScanResultsBean> list=new ArrayList<ScanResultsBean>();
		for (ScanResultsBean scanResultsBean : lists) {
			scanResultsBean.setScanResultsId(UUIDUtil.getUUID());
			scanResultsBean.setScanTaskId(uuid);
			list.add(scanResultsBean);
		}
		return list;
	}

	public List<com.zhhr.entity.ScanResults> changeType(List<ScanResultsBean> lists,String userId) {
		List<com.zhhr.entity.ScanResults>list=new ArrayList<ScanResults>();
        for (ScanResultsBean sc : lists) {
        	ScanResults scr=new ScanResults();
        	scr.setScanResultsId(sc.getScanResultsId());
        	scr.setScanTaskId(sc.getScanTaskId());
        	scr.setTableOwner(sc.getTableOwner());
        	scr.setTableName(sc.getTableName());
        	scr.setColumnName(sc.getColumnName());
        	scr.setElementId(sc.getElementId());
        	scr.setElementName(sc.getElementName());
        	scr.setSelectedAlgorithm(sc.getSelectedAlgorithm());
        	scr.setScanDate(sc.getScanDate());
        	scr.setStatus(sc.getStatus());
        	scr.setMatchingType(3);
        	scr.setSourceType(null);
        	scr.setSearchedCriteria(null);
        	scr.setExportStatus(null);
        	scr.setDataType(null);
        	scr.setAttribute1(sc.getAttribute1());
        	scr.setAttribute2(null);
        	scr.setAttribute3(sc.getAttribute3());
        	scr.setAttribute4(sc.getAttribute4());
        	scr.setAttribute5(sc.getAttribute5());
        	scr.setAttribute6(null);
        	scr.setAttribute7(null);
        	scr.setAttribute8(null);
        	scr.setAttribute9(null);
        	scr.setAttribute10(null);
        	scr.setCreatedBy(userId);
        	scr.setCreationDate(new Date());
        	scr.setLastUpdatedBy(userId);
        	scr.setLastUpdateDate(new Date());
        	scr.setDescription(null);
        	scr.setScanWay(sc.getScanWay()+"");
        	scr.setSecurityRuleName(sc.getSecurityRuleName());
        	list.add(scr);
		}
		return list;
	}
}

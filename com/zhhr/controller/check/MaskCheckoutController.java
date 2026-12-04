package com.zhhr.controller.check;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.core.checkout.CheckOutManager;
import com.core.mask.bean.TaskMsg;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTableMaskingCol;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.MaskCheckService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.vo.UserAndGroup;

/**
 * @author Tzl
 *脱敏校验
 */
@SuppressWarnings("unchecked")
@Controller
@RequestMapping("/check/check")
public class MaskCheckoutController extends BaseController{
	private static final long serialVersionUID = 1L;


	@Resource
	private MaskCheckService maskCheckService;
	
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@RequestMapping("/getTarget")
	public void getTarget(String businessType) {
		// 获取当前登录用户
		Users user = (Users) this.session.getAttribute("user");
		List<Map<String, String>> lists = maskCheckService.getTarget(businessType,user.getUserId());
		this.easyui_outJsonList(lists);
	}
	//------------------------------------------ zxs add 2017-07-11 ------------------------------------------------------------------------------------
	/**
	 * 查询用户下所有的任务
	 * @param page
	 * @param rows
	 */
	
	@RequestMapping("/selectAllTask")
	public void selectAllTask(@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows){
		PageInfo<CheckoutTask> pi = null;
		Users user = (Users) this.session.getAttribute("user");
		if(user!=null){
			String  userId = user.getUserId();
			if(userId!=null){
				pi =  maskCheckService.selectAllTask(userId,page,rows);
			}
		}
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
		
	}
	/**
	 * 根据主任务id 查询表任务
	 * @param checkoutTaskId
	 * @param page
	 * @param rows
	 */
	@RequestMapping("/selectAllTableTask")
	public void selectAllTableTask(String  checkoutTaskId ,@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows){
		PageInfo<CheckoutTable> pi = null;
		if(checkoutTaskId!=null){
			pi =  maskCheckService.selectAllTableTask(checkoutTaskId,page,rows);
		}
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	
	@RequestMapping("/selectTableAllColumnsTask")
	public void selectTableAllColumnsTask(String  checkoutTableId ,@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows){
		List<CheckoutTableMaskingCol> list = new ArrayList<CheckoutTableMaskingCol>();
		if(checkoutTableId!=null){
				list =  maskCheckService.selectTableAllColumnsTask(checkoutTableId);
		}
		PageInfo<CheckoutTableMaskingCol> pi = new PageInfo<CheckoutTableMaskingCol>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	
	@RequestMapping("/selectValueBymaskingColId")
	public void selectValueByMaskingColId(String  maskingColId ,@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows){
		List<HashMap> list = new ArrayList<HashMap>();
		if(maskingColId!=null){
				list =  maskCheckService.selectValueByMaskingColId(maskingColId);
		}
		PageInfo<HashMap> pi = new PageInfo<HashMap>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	@RequestMapping("/selectCheckOutTaskById")
	public void selectCheckOutTaskById(String  checkoutTaskId){
		CheckoutTask checkoutTask = maskCheckService.selectCheckOutTaskById(checkoutTaskId);
		this.outJson(checkoutTask);
	}
	
	@RequestMapping("/saveUpdate")
	public void saveUpdate(CheckoutTask  checkoutTask,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		Users user = (Users) this.session.getAttribute("user");
		int a = maskCheckService.saveUpdate(checkoutTask,file,user.getUserId());
		if(a==0){
			this.easyui_outJsonByMsg("修改失败");
		}else{
			this.easyui_outJsonByMsg("修改成功");
		}
		
	}
	@RequestMapping("/delete")
	public void delete(String checkoutTaskId){
		maskCheckService.delete(checkoutTaskId);
		this.easyui_outJsonByMsg("删除成功");
	}
	
	
	//------------------------------------------ zxs add end 2017-07-11 ------------------------------------------------------------------------------------

	@RequestMapping("/submitForm")
	public void submitForm(CheckoutTask checkoutTask,
				@RequestParam(value = "uploadFile", required = true) MultipartFile file){
		//获取文件名称
		String filename = file.getOriginalFilename();
		//获取文件扩展名
		String exName = ExcelUtil.getExtensionName(filename);
		if(!"xlsx".equalsIgnoreCase(exName)){
			this.easyui_outJsonByErrorMsg("文件格式和模板不符!");
			return;
		}
		Users user = (Users) this.session.getAttribute("user");
		String msg = maskCheckService.addCheckoutTask(checkoutTask,file,user.getUserId());
		if(null==msg || "".equals(msg)){
			this.easyui_outJsonByMsg("添加成功");
		}else{
			this.easyui_outJsonByErrorMsg(msg);
		}
	}
	
	  /**
	   * 启动任务
	 * @param id
	 */
	@RequestMapping("/startTask")
	  public void startTask( @RequestParam(required=true,defaultValue="") String id) {
		this.startTask(id,false);
	}
	
	
	/**
	 * 重新执行和执行的公用方法
	 * @param id
	 * @param b
	*/
	private void startTask(String id, boolean flag) {
		CheckoutTask task = maskCheckService.selectByPrimaryKey(id);
		String realPath = request.getSession().getServletContext().getRealPath(
				"");
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息
		Users user = (Users) session.getAttribute("user");

		sourceDef = sourceTargetDefService.selectByPrimaryKey(task
				.getSourceId());

		targetDef = sourceTargetDefService.selectByPrimaryKey(task
				.getTargetId());

		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			/*TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef,
					targetDef);
			if (!("0000".equals(taskMsg.getRetCode()))
					&& !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				this.easyui_outJsonByErrorMsg(taskMsg.getRetCode() + "--"
						+ taskMsg.getRetMessage());
				return;
			}*/

			TaskMsg msg = CheckOutManager.startTask(task, user, sourceDef,
					targetDef, realPath, flag);
			if (msg.isSuccess()) {
				this.easyui_outJsonByMsg(msg.getMsg());
			} else {
				this.easyui_outJsonByErrorMsg(msg.getMsg());
			}

		}
	}
	
	/**
	 * 下载模版
	 * 
	 * @param id
	 */
	@RequestMapping("/downloadTmp")
	public void downloadTmp(@RequestParam(required = true, defaultValue = "") String taskID) {
		if(taskID == null || "".equals(taskID)){
			this.easyui_outJsonByErrorMsg("参数错误！");
			return;
		}
		List<Map<String,Object>> list = maskCheckService.downloadTmp(taskID);
		Map<Object,String> headers = new LinkedHashMap<Object,String>();
		headers.put("SOURCE_OWNER", "源用户");
		headers.put("TABLE_NAME", "源表名");
		headers.put("MASKING_COL_NAME", "源列名");
		headers.put("UNIQUE_COL_NAME", "表唯一约束字段");
		headers.put("TARGET_OWNER", "目标用户");
		headers.put("DATA_COUNT_CHECKOUT", "数据量校验");
		headers.put("DATA_DISTINCT_CHECKOUT", "去重数据量校验");
		headers.put("DATA_CONTENT", "数据内容校验");
		try {
			ExcelUtil.exportExcel("数据脱敏校验", headers, list, UUID.randomUUID().toString()+".xlsx", response);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
}

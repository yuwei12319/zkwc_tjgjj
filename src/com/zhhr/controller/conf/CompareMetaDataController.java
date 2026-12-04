package com.zhhr.controller.conf;

import com.preview.SaveAndShowThread;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.service.TemplateRelationService;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;

@Controller
@RequestMapping("/compare/metadata")
public class CompareMetaDataController extends BaseController {

    private static Logger logger = Logger.getLogger(CompareMetaDataController.class);

    @Resource
    private TemplateRelationService templateRelationService;

    @RequestMapping("/samplePreView")
    public void samplePreView(@RequestParam(required=true)String sourceTargetId,
                              @RequestParam(required=true)String owner,
                              @RequestParam(required=true)String tableName,
                              @RequestParam(required=true)String colName,
                              @RequestParam(required=true)String scanTaskId,
                              @RequestParam(required=true)String elementId){

        TemplateRelation templateRelation = templateRelationService.selectByScanTaskIdAndElementId(scanTaskId, elementId);

        String ruleId = templateRelation.getSecurityRuleId();

        String columnNameAndAlgorithmId = colName+ "<>"+ruleId+"^;^";

        SaveAndShowThread saveAndShowThread = new SaveAndShowThread(columnNameAndAlgorithmId,sourceTargetId,owner,tableName);
        saveAndShowThread.mask();
        int flag = saveAndShowThread.getFlag();
        for(Object o:saveAndShowThread.getList()){
            System.out.println(o);
        }
        //if(1==flag){
        this.easyui_outPageJsonByMsg(saveAndShowThread.getList(), saveAndShowThread.getList().size(), "", "");
    }
}

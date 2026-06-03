import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.io.FileHandler;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.Wait;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

public class OrangeHRM {
    WebDriver driver;
    WebDriverWait wait;
    Properties prop;

    @BeforeClass
    @Parameters("browser")
    public void driverSetup(String browser) throws IOException {
        FileInputStream conf=new FileInputStream(System.getProperty("user.dir")+"\\src\\test data\\config.properties");
        prop=new Properties();
        prop.load(conf);

        if(browser.equalsIgnoreCase("chrome")){
            driver=new ChromeDriver();
        }
        else if(browser.equalsIgnoreCase("edge")){
            driver=new EdgeDriver();
        }
        else{
            System.out.println("Invalid browser name");
        }

        driver.get(prop.getProperty("url"));
        driver.manage().window().maximize();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(Long.parseLong(prop.getProperty("implicitWait"))));
        wait=new WebDriverWait(driver,Duration.ofSeconds(Long.parseLong(prop.getProperty("explicitWait"))));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//div[@class='orangehrm-login-logo']/img")));
        TakesScreenshot t=(TakesScreenshot)driver;
        File loginScreenShot=t.getScreenshotAs(OutputType.FILE);
        File desti=new File(System.getProperty("user.dir")+"\\src\\screenshots\\login.png");
        FileHandler.copy(loginScreenShot,desti);
    }


    @Test
    public void loginTest() throws IOException {

        FileInputStream loginDetails=new FileInputStream(System.getProperty("user.dir")+"\\src\\test\\resources\\loginDetails.xlsx");
        XSSFWorkbook wb=new XSSFWorkbook(loginDetails);
        XSSFSheet sheet=wb.getSheet(prop.getProperty("sheetName"));
        String userNameValue=sheet.getRow(1).getCell(0).getStringCellValue();
        String password=sheet.getRow(1).getCell(1).getStringCellValue();

        WebElement userName=wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));
        userName.sendKeys(userNameValue);
        WebElement pass=wait.until(ExpectedConditions.visibilityOfElementLocated((By.name("password"))));
        pass.sendKeys(password);
        WebElement lgnBtn=wait.until(ExpectedConditions.elementToBeClickable(driver.findElement(By.className("oxd-button"))));
        lgnBtn.click();
    }


    @Test(dependsOnMethods = "loginTest",priority = 2)
    public void dashboardTest() throws IOException {
        String currenturl=driver.getCurrentUrl();

        if(currenturl.contains("dashboard")){
            System.out.println("You are currently on the dashboard page");
            Assert.assertTrue(true);
        }
        else{
            Assert.assertTrue(false);
        }
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//div[@class='orangehrm-dashboard-widget-body']")));
        TakesScreenshot ss=(TakesScreenshot)driver;
        File dashSS=ss.getScreenshotAs(OutputType.FILE);
        File des=new File(System.getProperty("user.dir")+"\\src\\screenshots\\dashboard.png");
        FileHandler.copy(dashSS,des);
        wait.until(ExpectedConditions.elementToBeClickable(driver.findElement(By.xpath("//span[normalize-space()='Admin']")))).click();
    }


    @Test(dependsOnMethods = "dashboardTest", priority = 3)
    public void jobProfiles(){
        WebElement jobTab=wait.until(ExpectedConditions.elementToBeClickable(driver.findElement(By.xpath("//span[normalize-space()='Job']"))));
        jobTab.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("oxd-topbar-body-nav-tab-link")));
        List<WebElement> jobOptions=driver.findElements(By.className("oxd-topbar-body-nav-tab-link"));
        for(WebElement opt:jobOptions){
            if(opt.getText().equals("Job Titles")){
                opt.click();
                break;
            }
        }
        try {
            Wait<WebDriver> fWait = new FluentWait<>(driver)
                    .withTimeout(Duration.ofSeconds(5))
                    .pollingEvery(Duration.ofMillis(500))
                    .ignoring(Exception.class);
            List<WebElement> rows = fWait.until(d -> { List<WebElement> jobTitles = d.findElements(By.cssSelector(".oxd-table-body .oxd-table-row"));
                return jobTitles.isEmpty() ? null : jobTitles;
            });
            System.out.println("-----AVAILABLE JOB TITLES-----");
            for (WebElement jbs : rows) {
                System.out.println(jbs.findElement(By.cssSelector(".oxd-table-cell:nth-child(2)")).getText());
            }
        }
        catch(Exception e){
            System.out.println("Job Titles not visible yet, continuing test");
        }
    }


    @Test(dependsOnMethods = "jobProfiles",priority=4)
    public void addJobTitle(){
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath(prop.getProperty("Add")))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//label[text()='Job Title']/../following-sibling::div/input"))).sendKeys(prop.getProperty("jobTitle"));
        wait.until(ExpectedConditions.elementToBeClickable(driver.findElement(By.xpath("//button[normalize-space()='Save']")))).click();
        System.out.println("Successfully added new job title");
    }


    @Test(dependsOnMethods = "loginTest",priority=5)
    public void logoutTest() throws IOException, InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".oxd-userdropdown-name"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//a[normalize-space()='Logout']"))).click();
        TakesScreenshot ts=(TakesScreenshot)driver;
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//div[@class='orangehrm-login-logo']/img")));
        File src=ts.getScreenshotAs(OutputType.FILE);
        File dest=new File(System.getProperty("user.dir")+"\\src\\screenshots\\logout.png");
        FileHandler.copy(src,dest);
        driver.quit();
    }

}

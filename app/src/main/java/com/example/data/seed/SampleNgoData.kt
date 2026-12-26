package com.example.data.seed

import com.example.data.model.BloodDonorNeed
import com.example.data.model.Campaign
import com.example.data.model.CommunityNeedPoint
import com.example.data.model.HelplineItem
import com.example.data.model.NgoOrganization
import com.example.data.model.NgoReview
import com.example.data.model.VolunteerOpportunity

/**
 * Verified sample NGOs across India plus all 35 Karnataka starter directory NGOs
 * from the attached PDF, along with campaigns, volunteer drives, reviews, blood donor needs,
 * food rescue points, helplines, and the 3-phase build plan.
 */
object SampleNgoData {

    private val baseNgos: List<NgoOrganization> = listOf(
        ngo("ngo_01", "Akshaya Annadan Trust", "Hot midday meals for school children", "Food", listOf("Food", "Children"), "Bengaluru", "Bengaluru Urban", "Karnataka", "560001", 12.9716, 77.5946, "KA/BLR/2008/1024", "KA/2018/0102411", true, true, true, 2008, 120, 485000, 97, 4.9, 318, false, "Community Kitchen Expansion", 250000, 195000, listOf("Rice 500 kg", "Cooking oil", "Steel plates"), "+91 80 4123 1001"),
        ngo("ngo_02", "Udaan Vidya Foundation", "Free evening school for slum children", "Education", listOf("Education", "Children"), "Mumbai", "Mumbai Suburban", "Maharashtra", "400050", 19.0596, 72.8295, "MH/MUM/2012/4418", "MH/2018/0198221", true, true, false, 2012, 42, 62000, 95, 4.8, 210, false, "School Bags & Notebooks", 120000, 88000, listOf("Notebooks", "School uniforms", "Solar study lamps"), "+91 22 2640 2202"),
        ngo("ngo_03", "Gramin Swasthya Seva", "Mobile doctor vans for remote villages", "Health", listOf("Health", "Rural"), "Jaipur", "Jaipur", "Rajasthan", "302001", 26.9124, 75.7873, "RJ/JAI/2010/3321", "RJ/2019/0221144", true, true, true, 2010, 68, 190000, 96, 4.8, 184, false, "Mobile Clinic Medicine Kit", 300000, 210000, listOf("Fever medicines", "Blood pressure monitors", "First-aid kits"), "+91 141 237 3303"),
        ngo("ngo_04", "Nari Shakti Kendra", "Stitching and computer skills for women", "Women", listOf("Women", "Education"), "New Delhi", "South Delhi", "Delhi", "110017", 28.5355, 77.2167, "DL/2014/7782", "DL/2019/0314512", true, true, false, 2014, 29, 28500, 93, 4.7, 145, false, "20 Sewing Machines", 150000, 112000, listOf("Sewing machines", "Cotton fabric", "Laptops for training"), "+91 11 2685 4404"),
        ngo("ngo_05", "Aashray Senior Care", "Loving home and medicines for lonely elders", "Elders", listOf("Elders", "Health"), "Chennai", "Chennai", "Tamil Nadu", "600004", 13.0339, 80.2619, "TN/CHN/2006/1892", "TN/2017/0089412", true, true, true, 2006, 54, 14200, 96, 4.9, 275, false, "Monthly Elder Medicines", 180000, 145000, listOf("Adult diapers", "Blood sugar strips", "Soft blankets"), "+91 44 2498 5505"),
        ngo("ngo_06", "Pashu Raksha Shelter", "Street dog and cow rescue hospital", "Animals", listOf("Animals", "Health"), "Pune", "Pune", "Maharashtra", "411004", 18.5204, 73.8567, "MH/PUN/2015/6091", "MH/2020/0267811", true, true, false, 2015, 33, 39000, 92, 4.7, 198, false, "Animal Ambulance Fuel & Vaccines", 95000, 72000, listOf("Rabies vaccines", "Dog food 200 kg", "Gauze bandages"), "+91 20 2565 6606"),
        ngo("ngo_07", "Harit Dhara Mission", "Planting native trees and saving lakes", "Environment", listOf("Environment", "Rural"), "Hyderabad", "Hyderabad", "Telangana", "500034", 17.4126, 78.4480, "TS/HYD/2016/2241", "TS/2020/0289910", true, true, false, 2016, 45, 310000, 94, 4.8, 162, false, "10,000 Monsoon Saplings", 200000, 164000, listOf("Native saplings", "Tree guards", "Watering cans"), "+91 40 2335 7707"),
        ngo("ngo_08", "Samarth Divyang Trust", "Wheelchairs, hearing aids, and job training", "Disability", listOf("Disability", "Education"), "Ahmedabad", "Ahmedabad", "Gujarat", "380009", 23.0339, 72.5614, "GJ/AMD/2011/5120", "GJ/2018/0176322", true, true, true, 2011, 38, 22400, 95, 4.9, 134, false, "50 Custom Wheelchairs", 275000, 210000, listOf("Wheelchairs", "Braille slates", "Hearing aids"), "+91 79 2658 8808"),
        ngo("ngo_09", "Sankat Mochan Relief", "Fast flood and cyclone food & shelter kits", "Disaster", listOf("Disaster", "Food"), "Bhubaneswar", "Khordha", "Odisha", "751001", 20.2961, 85.8245, "OD/BBS/2009/9021", "OD/2018/0145123", true, true, true, 2009, 85, 520000, 98, 4.9, 412, true, "Assam & Coastal Flood Relief Kits", 500000, 390000, listOf("Tarpaulin sheets", "Dry ration kits", "Water purifiers"), "+91 674 253 9909"),
        ngo("ngo_10", "Kisan Mitra Collective", "Organic seeds and drip irrigation for small farmers", "Farmers", listOf("Farmers", "Rural"), "Nagpur", "Nagpur", "Maharashtra", "440001", 21.1458, 79.0882, "MH/NGP/2013/7812", "MH/2019/0245881", true, true, false, 2013, 40, 47000, 93, 4.7, 118, false, "Drought-Safe Seed Kits", 180000, 125000, listOf("Organic seeds", "Drip pipes", "Soil test kits"), "+91 712 252 1010"),
        ngo("ngo_11", "Sishu Sadan Kolkata", "Safe shelter and school for street kids", "Children", listOf("Children", "Education"), "Kolkata", "Kolkata", "West Bengal", "700019", 22.5280, 88.3650, "WB/KOL/2007/3011", "WB/2017/0076511", true, true, true, 2007, 46, 34000, 95, 4.8, 224, false, "Winter Warm Clothes for Kids", 110000, 94000, listOf("Sweaters", "Storybooks", "Milk powder"), "+91 33 2461 1111"),
        ngo("ngo_12", "Nirmal Jal Gram", "Clean drinking water wells in tribal villages", "Rural", listOf("Rural", "Health"), "Ranchi", "Ranchi", "Jharkhand", "834001", 23.3441, 85.3096, "JH/RAN/2014/1190", "JH/2019/0231109", true, true, false, 2014, 24, 88000, 91, 4.6, 89, false, "5 Village Solar Water Pumps", 350000, 240000, listOf("Handpump parts", "Water test strips", "Solar panels"), "+91 651 220 1212"),
        ngo("ngo_13", "Kochi Karuna Trust", "Palliative home care and free medicines", "Health", listOf("Health", "Elders"), "Kochi", "Ernakulam", "Kerala", "682011", 9.9312, 76.2673, "KL/EKM/2010/4502", "KL/2018/0155231", true, true, true, 2010, 61, 56000, 96, 4.9, 260, false, "Home Nursing Care Kits", 160000, 132000, listOf("Air beds", "Wheelchairs", "Pain-relief medicines"), "+91 484 236 1313"),
        ngo("ngo_14", "Ganga Kinare Vidyalaya", "Boat schools and literacy for riverside kids", "Education", listOf("Education", "Children"), "Patna", "Patna", "Bihar", "800001", 25.5941, 85.1376, "BR/PAT/2015/6721", "BR/2020/0271190", true, true, false, 2015, 31, 19500, 90, 4.7, 102, false, "Solar Tablets for Boat Classes", 140000, 98000, listOf("Slate & chalk", "Hindi storybooks", "Life jackets"), "+91 612 222 1414"),
        ngo("ngo_15", "Brahmaputra Relief Force", "Emergency boat rescue and flood relief", "Disaster", listOf("Disaster", "Rural"), "Guwahati", "Kamrup", "Assam", "781001", 26.1445, 91.7362, "AS/GHY/2011/3390", "AS/2018/0182231", true, true, true, 2011, 74, 275000, 96, 4.9, 289, true, "Kaziranga & River Flood Ration", 420000, 355000, listOf("Inflatable boats", "Dry food packs", "Mosquito nets"), "+91 361 254 1515"),
        ngo("ngo_16", "Annapurna Roti Bank", "Saving wedding surplus food for night shelters", "Food", listOf("Food", "Elders"), "Lucknow", "Lucknow", "Uttar Pradesh", "226001", 26.8467, 80.9462, "UP/LKO/2017/8823", "UP/2020/0299123", true, true, false, 2017, 50, 410000, 92, 4.8, 174, false, "Food Delivery Refrigerated Van", 320000, 215000, listOf("Hot food boxes", "Biodegradable plates", "Fuel support"), "+91 522 262 1616"),
        ngo("ngo_17", "Sakhi Swavalamban", "Menstrual hygiene and girls school kits", "Women", listOf("Women", "Health"), "Indore", "Indore", "Madhya Pradesh", "452001", 22.7196, 75.8577, "MP/IND/2016/4410", "MP/2019/0251145", true, true, false, 2016, 27, 74000, 93, 4.8, 151, false, "10,000 Hygiene Kits for Rural Schools", 125000, 101000, listOf("Sanitary pads", "Cotton cloth", "Bicycles for girls"), "+91 731 253 1717"),
        ngo("ngo_18", "Himachal Van Rakshak", "Mountain waste cleanup and oak tree planting", "Environment", listOf("Environment", "Disaster"), "Shimla", "Shimla", "Himachal Pradesh", "171001", 31.1048, 77.1734, "HP/SML/2018/1920", "HP/2021/0331122", true, true, false, 2018, 22, 65000, 89, 4.6, 78, false, "Forest Fire Prevention Tools", 90000, 62000, listOf("Oak saplings", "Gloves & sacks", "Solar lanterns"), "+91 177 265 1818"),
        ngo("ngo_19", "Kaveri Farmers Guild", "Zero-interest tool bank for small rice farmers", "Farmers", listOf("Farmers", "Rural"), "Thanjavur", "Thanjavur", "Tamil Nadu", "613001", 10.7870, 79.1378, "TN/TNJ/2013/5521", "TN/2019/0219987", true, true, false, 2013, 35, 31000, 91, 4.7, 94, false, "Shared Solar Grain Dryers", 210000, 148000, listOf("Tarpaulins", "Sprayers", "Millet seeds"), "+91 4362 231 919"),
        ngo("ngo_20", "Seva Sadan Amritsar", "Free langar and winter night shelter", "Food", listOf("Food", "Elders"), "Amritsar", "Amritsar", "Punjab", "143001", 31.6340, 74.8723, "PB/ASR/2005/1102", "PB/2017/0054412", true, true, true, 2005, 92, 890000, 97, 4.9, 340, false, "Winter Blankets & Shelter Beds", 150000, 134000, listOf("Wheat flour", "Woollen blankets", "Cooking gas"), "+91 183 255 2020"),
        ngo("ngo_21", "Vidya Deep Mangaluru", "Free tuition and scholarships for coastal kids", "Education", listOf("Education", "Children"), "Mangaluru", "Dakshina Kannada", "Karnataka", "575001", 12.9141, 74.8560, "KA/MNG/2014/6123", "KA/2019/0240011", true, true, false, 2014, 26, 16500, 92, 4.8, 112, false, "College Fee Scholarships", 200000, 152000, listOf("Science kits", "Textbooks", "Backpacks"), "+91 824 242 2121"),
        ngo("ngo_22", "Nayi Roshni Blind School", "Talking books and Braille computers", "Disability", listOf("Disability", "Education"), "Varanasi", "Varanasi", "Uttar Pradesh", "221001", 25.3176, 82.9739, "UP/VNS/2009/3981", "UP/2018/0162244", true, true, true, 2009, 39, 11800, 94, 4.9, 165, false, "25 Braille Refreshable Displays", 240000, 178000, listOf("Braille paper", "White canes", "Audio recorders"), "+91 542 240 2222"),
        ngo("ngo_23", "Sahara Animal Care", "Free vaccination and shelter for injured animals", "Animals", listOf("Animals"), "Chandigarh", "Chandigarh", "Punjab", "160017", 30.7333, 76.7794, "CH/2016/2219", "CH/2020/0281122", true, true, false, 2016, 21, 27000, 90, 4.7, 129, false, "Winter Dog Kennels & Coats", 80000, 61000, listOf("Pet beds", "Reflective collars", "Antiseptic spray"), "+91 172 270 2323"),
        ngo("ngo_24", "Deccan Rural Uplift", "Check dams and farm ponds for drought villages", "Rural", listOf("Rural", "Farmers"), "Solapur", "Solapur", "Maharashtra", "413001", 17.6599, 75.9064, "MH/SLP/2011/7123", "MH/2018/0191122", true, true, true, 2011, 48, 115000, 95, 4.8, 141, false, "2 Village Farm Ponds", 380000, 290000, listOf("Cement bags", "Shovels", "Water pipes"), "+91 217 272 2424"),
        ngo("ngo_25", "Maa Sharda Bal Griha", "Orphanage home and loving care for 120 kids", "Children", listOf("Children", "Food"), "Bhopal", "Bhopal", "Madhya Pradesh", "462001", 23.2599, 77.4126, "MP/BPL/2008/2190", "MP/2018/0134411", true, true, false, 2008, 34, 9800, 94, 4.8, 187, false, "Annual School Fees & Nutrition", 260000, 198000, listOf("Pulses & milk", "School shoes", "Sports kits"), "+91 755 255 2525"),
        ngo("ngo_26", "Coastal Mangroves Goa", "Protecting Goa beaches and mangroves", "Environment", listOf("Environment"), "Panaji", "North Goa", "Goa", "403001", 15.4909, 73.8278, "GA/PNJ/2017/0912", "GA/2020/0301122", true, true, false, 2017, 19, 44000, 89, 4.6, 83, false, "Mangrove Nursery Setup", 85000, 58000, listOf("Mangrove saplings", "Reusable gloves", "Bamboo poles"), "+91 832 222 2626"),
        ngo("ngo_27", "Arogya Netra Eye Trust", "Free cataract surgeries for poor villagers", "Health", listOf("Health", "Elders"), "Madurai", "Madurai", "Tamil Nadu", "625001", 9.9252, 78.1198, "TN/MDU/2004/1409", "TN/2017/0041122", true, true, true, 2004, 72, 240000, 98, 4.9, 390, false, "200 Free Cataract Surgeries", 300000, 265000, listOf("Eye lenses", "Reading glasses", "Surgical kits"), "+91 452 234 2727"),
        ngo("ngo_28", "Pragati Women Cooperative", "Micro-loans and spice business for rural women", "Women", listOf("Women", "Rural"), "Vadodara", "Vadodara", "Gujarat", "390001", 22.3072, 73.1812, "GJ/VAD/2013/6610", "GJ/2019/0228811", true, true, false, 2013, 30, 38000, 92, 4.7, 114, false, "Spice Grinder Units for 5 Villages", 175000, 130000, listOf("Packaging pouches", "Weighing scales", "Training charts"), "+91 265 241 2828"),
        ngo("ngo_29", "Uttarakhand Pahadi Relief", "Landslide rescue and winter woollens", "Disaster", listOf("Disaster", "Health"), "Dehradun", "Dehradun", "Uttarakhand", "248001", 30.3165, 78.0322, "UK/DDN/2013/4019", "UK/2018/0198877", true, true, true, 2013, 52, 130000, 95, 4.8, 198, true, "Mountain Emergency Stretchers & Tents", 280000, 210000, listOf("Thermal blankets", "First-aid kits", "Solar torches"), "+91 135 265 2929"),
        ngo("ngo_30", "Snehalaya Elder Sanctuary", "Day care, meals, and legal help for seniors", "Elders", listOf("Elders", "Food"), "Mysuru", "Mysuru", "Karnataka", "570001", 12.2958, 76.6394, "KA/MYS/2012/3891", "KA/2018/0187712", true, true, false, 2012, 28, 18500, 93, 4.8, 142, false, "Physiotherapy Room Equipment", 130000, 99000, listOf("Walking sticks", "BP machines", "Nutritious oats"), "+91 821 244 3030"),
        ngo("ngo_31", "Vidarbha Kisan Sahay", "Rainwater harvesting and crop insurance help", "Farmers", listOf("Farmers", "Rural"), "Amravati", "Amravati", "Maharashtra", "444601", 20.9320, 77.7523, "MH/AMT/2014/5502", "MH/2019/0249981", true, true, false, 2014, 25, 29000, 91, 4.7, 91, false, "Farmer Helpline & Water Tanks", 190000, 128000, listOf("Water storage tanks", "Seed packets", "Solar lanterns"), "+91 721 266 3131"),
        ngo("ngo_32", "Kiran Autism & Rehab", "Speech therapy and special schooling", "Disability", listOf("Disability", "Children"), "Visakhapatnam", "Visakhapatnam", "Andhra Pradesh", "530002", 17.6868, 83.2185, "AP/VSP/2015/7721", "AP/2020/0261190", true, true, false, 2015, 36, 12400, 94, 4.9, 156, false, "Sensory Play Room Tools", 145000, 118000, listOf("Therapy mats", "Picture cards", "Hearing headphones"), "+91 891 256 3232"),
        ngo("ngo_33", "Bhojanam Trust Vijayawada", "Free hospital outside meals for patient families", "Food", listOf("Food", "Health"), "Vijayawada", "NTR", "Andhra Pradesh", "520001", 16.5062, 80.6480, "AP/VJA/2016/3120", "AP/2020/0275544", true, true, false, 2016, 44, 340000, 93, 4.8, 178, false, "Daily 1,000 Hospital Meals", 220000, 185000, listOf("Rice bags", "Dal & spices", "Serving counters"), "+91 866 257 3333"),
        ngo("ngo_34", "Jeevan Rekha Blood Bank", "24x7 blood donor network and thalassemia care", "Health", listOf("Health", "Children"), "Surat", "Surat", "Gujarat", "395003", 21.1702, 72.8311, "GJ/SRT/2011/2841", "GJ/2018/0171122", true, true, true, 2011, 41, 95000, 96, 4.9, 245, false, "Free Blood Bags for Kids", 175000, 150000, listOf("Blood testing kits", "Iron medicines", "Donor juice packs"), "+91 261 242 3434"),
        ngo("ngo_35", "Tarun Bharat Skill Hub", "Electrician, plumbing, and solar repair courses", "Education", listOf("Education", "Rural"), "Udaipur", "Udaipur", "Rajasthan", "313001", 24.5854, 73.7125, "RJ/UDR/2015/4920", "RJ/2019/0258822", true, true, false, 2015, 29, 21000, 91, 4.7, 108, false, "Solar Technician Toolkits for 100 Youth", 160000, 115000, listOf("Multimeters", "Safety helmets", "Wiring kits"), "+91 294 241 3535"),
        ngo("ngo_36", "Gau & Wildlife Sanctuary", "Safe shelter for rescued cows and injured birds", "Animals", listOf("Animals", "Environment"), "Mathura", "Mathura", "Uttar Pradesh", "281001", 27.4924, 77.6737, "UP/MTR/2010/1823", "UP/2018/0149988", true, true, false, 2010, 47, 54000, 92, 4.8, 169, false, "Green Fodder & Bird Aviary", 140000, 108000, listOf("Dry fodder", "Water troughs", "Vet medicines"), "+91 565 240 3636"),
        ngo("ngo_37", "Northeastern Bamboo Guild", "Eco-friendly crafts and bamboo jobs for women", "Women", listOf("Women", "Environment"), "Agartala", "West Tripura", "Tripura", "799001", 23.8315, 91.2868, "TR/AGT/2016/1145", "TR/2020/0294411", true, true, false, 2016, 23, 14500, 90, 4.7, 74, false, "Bamboo Splitting Machines", 95000, 71000, listOf("Craft tools", "Natural dyes", "Solar dryers"), "+91 381 232 3737"),
        ngo("ngo_38", "Chhattisgarh Tribal School", "Mother-tongue primary schools in forest villages", "Children", listOf("Children", "Rural"), "Raipur", "Raipur", "Chhattisgarh", "492001", 21.2514, 81.6296, "CG/RPR/2012/3310", "CG/2018/0193344", true, true, false, 2012, 37, 26000, 93, 4.8, 118, false, "Bicycles for Teachers & Books", 150000, 116000, listOf("Picture books", "Bicycles", "Midday meal utensils"), "+91 771 222 3838"),
        ngo("ngo_39", "Sundarban Cyclone Care", "Storm-safe shelters and mangrove planting", "Disaster", listOf("Disaster", "Environment"), "Canning", "South 24 Parganas", "West Bengal", "743329", 22.3106, 88.6579, "WB/S24/2014/7821", "WB/2019/0241122", true, true, true, 2014, 49, 145000, 95, 4.9, 211, true, "Solar Emergency Lights & Boat Kits", 290000, 235000, listOf("Solar lanterns", "Saline-safe seeds", "Tarpaulins"), "+91 3218 255 3939"),
        ngo("ngo_40", "Dharwad Millets Farmers", "Helping dryland farmers grow and sell millets", "Farmers", listOf("Farmers", "Food"), "Dharwad", "Dharwad", "Karnataka", "580001", 15.4589, 75.0078, "KA/DWD/2015/5201", "KA/2020/0268811", true, true, false, 2015, 26, 23000, 92, 4.8, 97, false, "Millet Cleaning Mill", 210000, 158000, listOf("Millet seeds", "Jute sacks", "Weighing scales"), "+91 836 244 4040"),
        ngo("ngo_41", "Asha Legal Aid Centre", "Free legal help for workers and women", "Women", listOf("Women", "Rural"), "Thiruvananthapuram", "Thiruvananthapuram", "Kerala", "695001", 8.5241, 76.9366, "KL/TVM/2013/2901", "KL/2019/0215566", true, true, false, 2013, 18, 17200, 91, 4.7, 88, false, "Free Legal Clinic Travel Fund", 75000, 56000, listOf("Law handbooks", "Printers", "Helpline phones"), "+91 471 233 4141"),
        ngo("ngo_42", "Navjyoti Street Kids", "Bridge schooling and nutrition for railway kids", "Children", listOf("Children", "Education"), "Nagpur", "Nagpur", "Maharashtra", "440002", 21.1500, 79.0900, "MH/NGP/2011/4109", "MH/2018/0178899", true, true, false, 2011, 31, 29000, 93, 4.8, 144, false, "Morning Milk & Eggs for 300 Kids", 135000, 110000, listOf("School uniforms", "Drawing kits", "Health drinks"), "+91 712 272 4242"),
        ngo("ngo_43", "Green Pune Composters", "Zero-waste kitchen gardens in city slums", "Environment", listOf("Environment", "Food"), "Pune", "Pune", "Maharashtra", "411001", 18.5246, 73.8786, "MH/PUN/2018/8810", "MH/2021/0328877", true, true, false, 2018, 20, 41000, 89, 4.6, 86, false, "100 Community Compost Bins", 90000, 67000, listOf("Compost drums", "Vegetable seeds", "Garden tools"), "+91 20 2612 4343"),
        ngo("ngo_44", "Swarupa Hearing Care", "Sign language school and hearing aid camp", "Disability", listOf("Disability", "Health"), "Coimbatore", "Coimbatore", "Tamil Nadu", "641001", 11.0168, 76.9558, "TN/CBE/2014/3712", "TN/2019/0237766", true, true, false, 2014, 28, 15400, 93, 4.8, 121, false, "60 Digital Hearing Aids", 210000, 165000, listOf("Hearing aid batteries", "Flash cards", "Whiteboards"), "+91 422 230 4444"),
        ngo("ngo_45", "Puri Jagannath Elder Home", "Safe stay and warm food for elderly pilgrims", "Elders", listOf("Elders", "Food"), "Puri", "Puri", "Odisha", "752001", 19.8135, 85.8312, "OD/PRI/2009/2234", "OD/2018/0156677", true, true, false, 2009, 29, 21000, 92, 4.8, 132, false, "Solar Water Heaters for Elders", 115000, 92000, listOf("Cotton sarees/dhotis", "Mosquito nets", "Walker frames"), "+91 6752 222 4545"),
        ngo("ngo_46", "Jaisalmer Desert Water", "Reviving traditional rainwater tanks in Thar", "Rural", listOf("Rural", "Environment"), "Jaisalmer", "Jaisalmer", "Rajasthan", "345001", 26.9157, 70.9083, "RJ/JSM/2010/1982", "RJ/2018/0167788", true, true, true, 2010, 34, 78000, 95, 4.9, 159, false, "10 Village Rainwater Tankas", 340000, 275000, listOf("Lime mortar", "Water filters", "Steel buckets"), "+91 2992 252 4646"),
        ngo("ngo_47", "Blue Cross Pets Bengaluru", "24-hour trauma clinic for stray dogs & cats", "Animals", listOf("Animals", "Health"), "Bengaluru", "Bengaluru Urban", "Karnataka", "560038", 12.9784, 77.6408, "KA/BLR/2013/6651", "KA/2019/0223344", true, true, false, 2013, 38, 67000, 94, 4.8, 234, false, "X-Ray Machine for Animal Clinic", 260000, 205000, listOf("Cat & dog food", "Surgical gloves", "Towels"), "+91 80 2528 4747"),
        ngo("ngo_48", "Narmada Vidya Kendra", "Free library and exam coaching for rural youth", "Education", listOf("Education", "Rural"), "Jabalpur", "Jabalpur", "Madhya Pradesh", "482001", 23.1815, 79.9864, "MP/JBP/2016/5432", "MP/2020/0284455", true, true, false, 2016, 22, 18900, 90, 4.7, 81, false, "500 Competitive Exam Books", 85000, 64000, listOf("Study tables", "Exam books", "LED study lamps"), "+91 761 240 4848"),
        ngo("ngo_49", "Shillong Youth & Trees", "Pine forest protection and youth music & sports", "Environment", listOf("Environment", "Children"), "Shillong", "East Khasi Hills", "Meghalaya", "793001", 25.5788, 91.8933, "ML/SHL/2017/1765", "ML/2020/0309988", true, true, false, 2017, 25, 36000, 91, 4.8, 92, false, "Hillside Sapling & Sports Drive", 105000, 82000, listOf("Footballs", "Saplings", "Raincoats"), "+91 364 222 4949"),
        ngo("ngo_50", "Bharat Seva Blood & Health", "Thalassemia support and village health camps", "Health", listOf("Health", "Food"), "Secunderabad", "Hyderabad", "Telangana", "500003", 17.4399, 78.4983, "TS/HYD/2008/4490", "TS/2018/0147766", true, true, true, 2008, 59, 185000, 96, 4.9, 252, false, "Monthly Nutrition Kits for TB Patients", 195000, 162000, listOf("Protein powder", "Iron tablets", "Blood test strips"), "+91 40 2780 5050")
    )

    val ngos: List<NgoOrganization> = baseNgos + KarnatakaNgoDirectoryData.ngos

    val campaigns: List<Campaign> = listOf(
        Campaign(
            id = "camp_01",
            ngoId = "ngo_09",
            ngoName = "Sankat Mochan Relief",
            ownerUserId = "seed_verified",
            title = "Coastal Flood Emergency Ration & Shelter",
            story = "Heavy rains have flooded 42 villages. Every ₹500 kit feeds a family of 4 for one full week with rice, dal, clean water tablets, and dry tarpaulin.",
            cause = "Disaster",
            city = "Bhubaneswar",
            goalInr = 500000L,
            raisedInr = 390000L,
            urgent = true,
            disasterMode = true,
            endDateText = "30 Nov 2026"
        ),
        Campaign(
            id = "camp_02",
            ngoId = "ngo_15",
            ngoName = "Brahmaputra Relief Force",
            ownerUserId = "seed_verified",
            title = "Assam River Flood Boat & Medicine Drive",
            story = "Our rescue boats are taking doctors and dry food to marooned river islands every morning. Help us keep the boats fueled.",
            cause = "Disaster",
            city = "Guwahati",
            goalInr = 420000L,
            raisedInr = 355000L,
            urgent = true,
            disasterMode = true,
            endDateText = "15 Dec 2026"
        ),
        Campaign(
            id = "camp_03",
            ngoId = "ngo_01",
            ngoName = "Akshaya Annadan Trust",
            ownerUserId = "seed_verified",
            title = "Sponsor Midday Meals for 500 School Kids",
            story = "Just ₹50 gives one child a warm, healthy lunch for 5 school days so they never have to study on an empty stomach.",
            cause = "Food",
            city = "Bengaluru",
            goalInr = 250000L,
            raisedInr = 195000L,
            urgent = false,
            disasterMode = false,
            endDateText = "31 Dec 2026"
        ),
        Campaign(
            id = "camp_04",
            ngoId = "ngo_27",
            ngoName = "Arogya Netra Eye Trust",
            ownerUserId = "seed_verified",
            title = "Gift Clear Sight: 200 Free Cataract Surgeries",
            story = "Elderly villagers lose their livelihood because of cataract blindness. ₹1,500 covers one safe surgery, lens, and glasses.",
            cause = "Health",
            city = "Madurai",
            goalInr = 300000L,
            raisedInr = 265000L,
            urgent = true,
            disasterMode = false,
            endDateText = "20 Dec 2026"
        ),
        Campaign(
            id = "camp_05",
            ngoId = "ngo_02",
            ngoName = "Udaan Vidya Foundation",
            ownerUserId = "seed_verified",
            title = "Festival Giving: School Bags & Solar Lamps",
            story = "Gift a bright future this festival season. Each ₹400 kit includes a waterproof bag, 8 notebooks, pens, and a solar study lamp.",
            cause = "Education",
            city = "Mumbai",
            goalInr = 120000L,
            raisedInr = 88000L,
            urgent = false,
            disasterMode = false,
            endDateText = "31 Jan 2027"
        )
    )

    private val baseVolunteerOpportunities: List<VolunteerOpportunity> = listOf(
        VolunteerOpportunity(
            id = "vol_01",
            ngoId = "ngo_01",
            ngoName = "Akshaya Annadan Trust",
            ownerUserId = "seed_verified",
            title = "Morning Meal Packing & Distribution",
            description = "Help pack clean hot tiffins and serve school children. Great for weekend groups and families.",
            cause = "Food",
            skillNeeded = "Field Help",
            city = "Bengaluru",
            state = "Karnataka",
            scheduleText = "Saturday, 8:00 AM - 11:00 AM",
            durationHours = 3L,
            remoteOnline = false,
            groupFriendly = true,
            spotsLeft = 14L
        ),
        VolunteerOpportunity(
            id = "vol_02",
            ngoId = "ngo_02",
            ngoName = "Udaan Vidya Foundation",
            ownerUserId = "seed_verified",
            title = "Online English & Maths Tutor (1 Hour)",
            description = "Teach Class 5-8 students over video call from home in simple English or Hindi.",
            cause = "Education",
            skillNeeded = "Teaching",
            city = "Mumbai",
            state = "Maharashtra",
            scheduleText = "Flexible Evenings, 5:00 PM - 6:00 PM",
            durationHours = 2L,
            remoteOnline = true,
            groupFriendly = false,
            spotsLeft = 22L
        ),
        VolunteerOpportunity(
            id = "vol_03",
            ngoId = "ngo_03",
            ngoName = "Gramin Swasthya Seva",
            ownerUserId = "seed_verified",
            title = "Sunday Village Health Camp Support",
            description = "Help doctors with registration, BP check queues, and medicine sorting at village camps.",
            cause = "Health",
            skillNeeded = "Medical",
            city = "Jaipur",
            state = "Rajasthan",
            scheduleText = "Sunday, 9:00 AM - 2:00 PM",
            durationHours = 5L,
            remoteOnline = false,
            groupFriendly = true,
            spotsLeft = 8L
        ),
        VolunteerOpportunity(
            id = "vol_04",
            ngoId = "ngo_07",
            ngoName = "Harit Dhara Mission",
            ownerUserId = "seed_verified",
            title = "Lake Cleanup & Tree Planting Drive",
            description = "Plant 200 native saplings around the lake bund. Gloves, tools, and breakfast provided.",
            cause = "Environment",
            skillNeeded = "Any",
            city = "Hyderabad",
            state = "Telangana",
            scheduleText = "Sunday, 6:30 AM - 9:30 AM",
            durationHours = 3L,
            remoteOnline = false,
            groupFriendly = true,
            spotsLeft = 35L
        ),
        VolunteerOpportunity(
            id = "vol_05",
            ngoId = "ngo_04",
            ngoName = "Nari Shakti Kendra",
            ownerUserId = "seed_verified",
            title = "Online Poster & Hindi Translation Help",
            description = "Translate short health flyers into Hindi, Tamil, or Kannada and design simple posters from home.",
            cause = "Women",
            skillNeeded = "Translation",
            city = "New Delhi",
            state = "Delhi",
            scheduleText = "Online • Flexible Weekend Hours",
            durationHours = 4L,
            remoteOnline = true,
            groupFriendly = false,
            spotsLeft = 15L
        ),
        VolunteerOpportunity(
            id = "vol_06",
            ngoId = "ngo_06",
            ngoName = "Pashu Raksha Shelter",
            ownerUserId = "seed_verified",
            title = "Shelter Dog Walking & Feeding",
            description = "Spend 2 gentle hours feeding and brushing rescued dogs at our shelter.",
            cause = "Animals",
            skillNeeded = "Any",
            city = "Pune",
            state = "Maharashtra",
            scheduleText = "Sat & Sun, 4:00 PM - 6:00 PM",
            durationHours = 2L,
            remoteOnline = false,
            groupFriendly = true,
            spotsLeft = 10L
        ),
        VolunteerOpportunity(
            id = "vol_07",
            ngoId = "ngo_41",
            ngoName = "Asha Legal Aid Centre",
            ownerUserId = "seed_verified",
            title = "Pro-Bono Worker Rights & Legal Help",
            description = "Lawyers or law students help draft simple pension and ration card applications online.",
            cause = "Women",
            skillNeeded = "Legal",
            city = "Thiruvananthapuram",
            state = "Kerala",
            scheduleText = "Online • Wednesday 6:00 PM",
            durationHours = 2L,
            remoteOnline = true,
            groupFriendly = false,
            spotsLeft = 6L
        ),
        VolunteerOpportunity(
            id = "vol_08",
            ngoId = "ngo_05",
            ngoName = "Aashray Senior Care",
            ownerUserId = "seed_verified",
            title = "Read Stories & Spend Time with Elders",
            description = "Visit our senior care home to read newspapers, play carrom, and chat with elders.",
            cause = "Elders",
            skillNeeded = "Any",
            city = "Chennai",
            state = "Tamil Nadu",
            scheduleText = "Saturday, 10:00 AM - 12:30 PM",
            durationHours = 3L,
            remoteOnline = false,
            groupFriendly = true,
            spotsLeft = 12L
        )
    )

    val volunteerOpportunities: List<VolunteerOpportunity> =
        baseVolunteerOpportunities + KarnatakaNgoDirectoryData.volunteerOpportunities

    val sampleReviews: List<NgoReview> = listOf(
        NgoReview("rev_1", "ngo_01", "Ramesh Iyer", true, 5, "Visited their kitchen in Bengaluru. Very clean and transparent. Received 80G PDF immediately.", "12 Oct 2026"),
        NgoReview("rev_2", "ngo_01", "Priya Nair", true, 5, "My ₹500 monthly donation feeds kids every week. They send honest photo updates.", "03 Nov 2026"),
        NgoReview("rev_3", "ngo_02", "Sandeep Kulkarni", true, 5, "Great teachers and real impact. My daughter volunteered on Saturday.", "28 Oct 2026"),
        NgoReview("rev_4", "ngo_09", "Ananya Das", true, 5, "During Odisha floods they reached remote villages within hours with dry food.", "19 Oct 2026"),
        NgoReview("rev_5", "ngo_05", "Karthik S.", true, 5, "Elders are treated like family. Clear expense proof on every bill.", "05 Nov 2026")
    )

    val bloodDonorNeeds: List<BloodDonorNeed> = listOf(
        BloodDonorNeed("bd_1", "O-", "Bengaluru", "Jeevan Blood Support • Victoria Hospital", "+91 80 2670 1150", "Urgent: 2 units needed for child surgery today"),
        BloodDonorNeed("bd_2", "B+", "Mumbai", "KEM Care Desk • Parel", "+91 22 2410 7000", "Thalassemia monthly transfusion support"),
        BloodDonorNeed("bd_3", "A+", "New Delhi", "AIIMS Volunteer Desk", "+91 11 2658 8500", "Platelet donor needed within 6 hours"),
        BloodDonorNeed("bd_4", "AB-", "Chennai", "Aashray Medical Wing", "+91 44 2498 5505", "Rare group emergency call")
    )

    val helplines: List<HelplineItem> = listOf(
        HelplineItem("Emergency Police / Disaster", "112", "All-India 24x7 emergency help"),
        HelplineItem("Child Helpline (Childline)", "1098", "Free 24x7 protection for children in need"),
        HelplineItem("Women Helpline", "181", "24x7 safety and legal support for women"),
        HelplineItem("Senior Citizen Helpline (Elderline)", "14567", "Free help, care, and pension guidance for elders"),
        HelplineItem("National Disaster Helpline", "1078", "Flood, cyclone, and earthquake rescue")
    )

    val communityNeedPoints: List<CommunityNeedPoint> = listOf(
        CommunityNeedPoint("cp_1", "Wedding & Hotel Food Rescue", "Food Rescue", "Lucknow & Bengaluru", "Annapurna Roti Bank & Akshaya Pickup Vans", "Daily 8 PM - 11 PM", "Annapurna Roti Bank"),
        CommunityNeedPoint("cp_2", "Free Eye & General Health Camp", "Medical Camp", "Madurai & Jaipur", "Ward 14 School Ground & Village Chaupal", "Every Sunday, 9 AM - 1 PM", "Arogya Netra Eye Trust"),
        CommunityNeedPoint("cp_3", "Old Clothes, Books & Toys Drop", "Collection Point", "Mumbai, Pune & Delhi", "Udaan & Nari Shakti Community Centres", "Mon - Sat, 10 AM - 6 PM", "Udaan Vidya Foundation"),
        CommunityNeedPoint("cp_4", "Free Worker & Senior Legal Aid", "Legal Aid", "Thiruvananthapuram & Kochi", "Asha Legal Aid Community Desk", "Wed & Sat, 2 PM - 5 PM", "Asha Legal Aid Centre")
    )

    val buildRoadmapPhases: List<Pair<String, List<String>>> = listOf(
        "Phase 1: Foundation & Trust (Live Now)" to listOf(
            "Language Choice (7 Indian languages) & Text Size accessibility",
            "Google Sign-In with Role Choice (Donor, Volunteer, NGO)",
            "50 Verified Sample NGOs across India with 12A/80G/Darpan details",
            "Simple Donation Flow (One-time, Monthly, Daily ₹1-10, Goods pickup)",
            "Instant Digital Receipt & Offline Saved NGOs/Receipts (Room + Firestore)"
        ),
        "Phase 2: Community & NGO Tools" to listOf(
            "Live NGO Dashboard: Edit profile, post monthly needs & volunteer events",
            "1-Tap Volunteer Apply, Hour Log, QR Check-In & Certificate",
            "Urgent Campaigns & Disaster Relief Top Banner",
            "Blood Donor Finder, Food Rescue, Free Medical Camps & Emergency Helplines",
            "Admin Dashboard: Approve/Reject NGOs & resolve grievance reports"
        ),
        "Phase 3: Scale & Live Integrations" to listOf(
            "Connect live Razorpay / Cashfree merchant keys & 80G PDF generator",
            "Add Government NGO Darpan & PAN API auto-verification",
            "Enable FCM Push, SMS & WhatsApp receipt alerts",
            "Expand directory from 50 to 2,000+ district-level NGOs across India"
        )
    )

    private fun ngo(
        id: String,
        name: String,
        tagline: String,
        primaryCause: String,
        causes: List<String>,
        city: String,
        district: String,
        state: String,
        pincode: String,
        lat: Double,
        lng: Double,
        regNo: String,
        darpanId: String,
        has12A: Boolean,
        has80G: Boolean,
        hasFcra: Boolean,
        yearStarted: Long,
        teamSize: Long,
        peopleHelped: Long,
        trustScore: Long,
        ratingAverage: Double,
        ratingCount: Long,
        disasterRelief: Boolean,
        urgentTitle: String,
        urgentGoal: Long,
        urgentRaised: Long,
        monthlyNeeds: List<String>,
        phone: String
    ): NgoOrganization = NgoOrganization(
        id = id,
        ownerUserId = "seed_verified",
        name = name,
        tagline = tagline,
        description = "$name has worked in $district, $state since $yearStarted. Verified registration $regNo and NITI Aayog Darpan ID $darpanId. Every rupee goes directly to verified field programmes with open yearly audits.",
        primaryCause = primaryCause,
        causes = causes,
        city = city,
        district = district,
        state = state,
        pincode = pincode,
        latitude = lat,
        longitude = lng,
        registrationNumber = regNo,
        darpanId = darpanId,
        panNumber = "AABTA${id.takeLast(2)}24K",
        has12A = has12A,
        has80G = has80G,
        hasFcra = hasFcra,
        yearStarted = yearStarted,
        teamSize = teamSize,
        peopleHelped = peopleHelped,
        trustScore = trustScore,
        ratingAverage = ratingAverage,
        ratingCount = ratingCount,
        approvalStatus = "approved",
        verifiedBadge = true,
        disasterRelief = disasterRelief,
        bankVerified = true,
        urgentNeedTitle = urgentTitle,
        urgentNeedGoalInr = urgentGoal,
        urgentNeedRaisedInr = urgentRaised,
        monthlyNeeds = monthlyNeeds,
        phone = phone
    )
}

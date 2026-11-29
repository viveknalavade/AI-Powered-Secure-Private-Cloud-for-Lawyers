from pypdf import PdfReader
p=PdfReader(r'C:/Users/Vivek/Downloads/class.pptx (2).pdf')
for i in [1,2,9,10]:
 print(i+1,[str(x.get_object().get('/BaseFont')) for x in p.pages[i]['/Resources'].get_object().get('/Font',{}).get_object().values()])
